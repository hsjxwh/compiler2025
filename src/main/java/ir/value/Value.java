package ir.value;

import asm.VirtualRegister;
import ir.LLVMContext;
import ir.identity.LLVMTypesEN;
import ir.type.LLVMType;

import java.util.*;

import ir.value.constant.Constant;
import ir.value.constant.ConstantExpr;
import ir.value.constant.GlobalVariable;
import ir.value.function.Function;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;
import ir.value.use.Use;
import ir.value.use.User;
import table.Scope;
import tool.MyFunctionInterface;

public class Value {
    //表明当前值被哪些use使用
    Use usedHead=null;
    Use usedTail=null;
    public LLVMType type;
    LLVMContext context;
    //使用的值数量
    public int numberUseOperate;
    //用于大类型type下面的小类型。
    private final int subClassId;
    //一个可以被子类自由使用的字段
    protected int subClassData;
    //抢占寄存器优先系数,optimizationScore大的数据优先得到寄存器，可以抢占比自己低分的寄存器
    int optimizationScore=-1;
    //标记是否由显示命名
    boolean hasName=true;
    //名字
    public String name;
    //分配的虚拟寄存器
    VirtualRegister virtualRegister;
    //当前值是否是参数
    boolean isArg=false;
    //当当前值是参数且被数据存放在栈空间的时候，index不为-1.且index表示当前参数是相对于当前函数fp上上正偏移后的第i个八字节空间
    int index=-1;
    int dataSize;

    protected Value(LLVMType type, int subClassId) {
        this.type = type;
        this.subClassId = subClassId;
    }

    LLVMContext getContext() {
        return context;
    }

    public static boolean contains(Value expr,Value v){
        if(expr==v)
            return true;
        //非常量不可以包裹在常量表达式中
        if(!(v instanceof Constant))
            return false;
        //得常量表达式无需递归
        if(!(expr instanceof ConstantExpr))
            return false;
        else{
            return contains(new IdentitySet(),(ConstantExpr)expr,(Constant) v);
        }
    }

//    //将所有使用此值的User的操作数
//    public void changeAllUseWith(Value v){
//
//    }

    //检查替换值是否出现嵌套的情况
    public static boolean contains(IdentitySet identitySet, ConstantExpr expr, Constant constant){
        //待检查的expr，防止递归深度过深栈溢出
        Deque<ConstantExpr> stack = new ArrayDeque<ConstantExpr>();
        stack.push(expr);
        //已经加入过，返回
        if(!identitySet.add(expr))
            return false;
        //使用final常量
        final Constant target = constant;
        MyFunctionInterface.Processor<Use> processor=MyFunctionInterface.createProcessor((use, index) -> {
            Value v = use.getVal();
            if (v == target) {
                return true;
            }
            if (v instanceof ConstantExpr c&&identitySet.add(c)) {
                stack.push(c);
            }
            return false;
        });
        while(!stack.isEmpty()){
            if(stack.pop().forEachOperand(processor))
                return true;
        }
        return false;
    }

    //当当前phiNode的所有使用者的use的操作数改成value,如果是常量的话还可以进一步替换
    public void replaceAllPhiUsesWith(Value value){
        if(value==null||usedHead==null)
            return;
        boolean isConst=value instanceof Constant;
        Use use=usedHead;
        Use next=use.nextUse;
        do{
            use.set(value);
            User user=use.getParent();
            //是常量的话，使用她的指令都可以进行优化，否则值管phinode
            if(isConst){
                user.checkIfCanSimplify();
            }
            else if(user instanceof PHINode)
                user.checkIfCanSimplify();
            use=next;
            if(next!=null)
                next=next.nextUse;
        }while(use!=null);
    }


    //讲此value对应的所有使用者中的使用链use-value的value改成新的value
    //当前只针对指令的结果可以替换为整数的情况
    public void replaceAllUsesWith(Value v){
        if(v==null||contains(v,this)||v.getType()!=type)
            throw new IllegalArgumentException("替换所有值失败,检查代码");
        Use use = usedHead;
        while(use!=null){
            //先存放下一个use节点
            Use temp=use.getNextUse();
            use.set(v);
            User u=use.getParent();
            u.checkIfCanSimplify();
            use=temp;
        }
    }

//    public void setArguments(ArrayList<Argument> arguments) {
//        ?
//    }

    //默认返回
    public boolean isConstant() {
        if(this instanceof GlobalVariable globalVariable)
            return globalVariable.isConstant();
        return subClassId>=3&&subClassId<=6;
    }

    //给当前的value对象添加使用者，令他作为使用者链表新的头节点
    public void addUse(Use use){
        if(usedHead==null)
            usedTail=use;
        else if(usedHead==usedTail){
            use.addToList(usedTail);
            usedHead=use;
            return;
        }
        use.addToList(usedHead);
        usedHead=use;
    }

    //设置名字，如果有旧名字要更新
    public void setName(String newName) {
        if(Objects.equals(newName,this.name))
            return;
        if(getSubClassId()== LLVMTypesEN.VoidType)
            throw new IllegalArgumentException("不能为空类型命名");
        setNameImpl(newName);
    }

    void setNameImpl(String newName){
        if(this.name!=null&&(this instanceof GlobalVariable||this instanceof Function))
            throw new IllegalArgumentException("全局标识符和函数禁止重命名");
        this.name=newName;
        hasName=newName!=null&&!newName.isEmpty();
    }

    public boolean hasName() {
        return hasName;
    }

    public void setHasName(boolean hasName) {
        this.hasName = hasName;
    }

    public int getSubClassData() {
        return subClassData;
    }

    public void setSubClassData(int subClassData) {
        this.subClassData = subClassData;
    }

    public void setSubClassId(int subClassId) {
        this.subClassData = subClassId;
    }

    public int getNumberUseOperate() {
        return numberUseOperate;
    }

    public void setNumberUseOperate(int numberUseOperate) {
        this.numberUseOperate = numberUseOperate;
    }

    public int getSubClassId() {
        return subClassId;
    }

    public String getName() {
        return name;
    }

    public LLVMType getType() {
        return type;
    }


    public Use getUsedHead() {
        return usedHead;
    }

    public void setUsedHead(Use usedHead) {
        this.usedHead = usedHead;
    }

    public Use getUsedTail() {
        return usedTail;
    }

    public void setUsedTail(Use usedTail) {
        this.usedTail = usedTail;
    }

    public VirtualRegister getVirtualRegister() {
        return virtualRegister;
    }

    public void setVirtualRegister(VirtualRegister virtualRegister) {
        this.virtualRegister = virtualRegister;
    }

    //惰性加载，需要的时候才计算
    public int getOptimizationScore() {
        if(optimizationScore==-1){
            optimizationScore=calculateOptimizationScore();
        }
        return optimizationScore;
    }

    public int calculateOptimizationScore(){
        int useThisSSANum=((Instruction)usedTail.getParent()).getParent().traverseFindAllBlock(((Instruction)usedHead.getParent()).getParent());
        Use use=usedHead;
        while(use!=null){
            useThisSSANum+=2;
            use=use.nextUse;
        }
        return useThisSSANum;
    }

    public int getDataSize(){
        return dataSize;
    }

    public boolean isArg() {
        return isArg;
    }

    public void setArg(boolean arg) {
        isArg = arg;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    //如果当前的两个操作数都是整数的话，可以简化
    public void checkIfCanSimplify(){
        return;
    }

    //打印信息,由子类重写
    public String printInform(){
        return null;
    }
}
