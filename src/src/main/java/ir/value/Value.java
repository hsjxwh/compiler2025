package ir.value;

import ir.LLVMContext;
import ir.identity.LLVMTypesEN;
import ir.type.LLVMType;

import java.util.*;

import ir.value.constant.Constant;
import ir.value.constant.ConstantExpr;
import ir.value.constant.GlobalVariable;
import ir.value.function.Function;
import ir.value.use.Use;
import table.Scope;
import tool.MyFunctionInterface;

public class Value {
    //表明当前值被哪些use使用
    Use usedHead=null;
    public LLVMType type;
    LLVMContext context;
    //使用的值数量
    public int numberUseOperate;
    //用于大类型type下面的小类型。
    private final int subClassId;
    //一个可以被子类自由使用的字段
    protected int subClassData;
    //标记是否由显示命名
    boolean hasName=true;
    //名字
    public String name;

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

    //将所有使用此值的User的操作数
    public void changeAllUseWith(Value v){

    }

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



//    //讲此value对应的所有使用者中的使用链use-value的value改成新的value
//    public void replaceAllUsesWith(Value v){
//        if(v==null||contains(v,this)||v.getType()!=type)
//            throw new IllegalArgumentException("替换所有值失败,检查代码");
//        Use use = usedHead;
//        while(use!=null){
//            //先存放下一个use节点
//            Use temp=use.getNextUse();
//            User u=use.getParent();
//            //由于常量的不可变性，需要特殊处理，因为此user是一个常量，那么他的操作数就不可以更改
//            //因为全局常量是唯一的，改了所有地方都会改
//            // 因此得获取一个新的user，然后利用此user的replaceAllUsesWith改变这一处的所有使用者
//            if(u instanceof Constant && !(u instanceof GlobalValue)){
//                Constant c=(Constant)u;
//                c.handleOperandChange(this,v);
//            }
//            else
//                use.set(v);
//            use=temp;
//        }
//        针对代码块的操作
//    }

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

    //打印信息,由子类重写
    public String printInform(){
        return null;
    }
}
