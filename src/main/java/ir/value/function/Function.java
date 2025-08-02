package ir.value.function;

import asm.Label;
import asm.identity.Register;
import ir.Module;
import ir.identity.ValueType;
import ir.type.*;
import ir.value.BasicBlock;
import ir.identity.Linkage;
import ir.value.constant.GlobalValue;
import ir.value.instruction.Instruction;
import table.FunctionTb;
import table.Ident;
import tool.MyFunctionInterface;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import static ir.GlobalStore.symbolTable;

public class Function extends GlobalValue {
    //物理的块链表链表头head和链表尾tail
    BasicBlock head=null;
    BasicBlock tail=null;
    public Instruction notAlloca=null;
    //标记是否为库函数
    private boolean isLibFunction;
    LLVMType returnType;
    //变量名对应的版本号
    Map<String,Integer> varCounter=new HashMap<>();
    //不可变形参列表参数名字
    private ArrayList<String> arguments;
    ArrayList<Argument> args;
    int numArgs;
    //链接类型
    int linkage;
    //块命名计数器
    private int blockCounter=0;
    //入口块
    public BasicBlock entry;
    //结束块
    public BasicBlock endBlock;
    //临时ssa计数器，用于技术
    int tempCounter=0;
    //函数是否是叶子函数，即不调用其他函数
    boolean isLeaf=false;
    //函数是否有使用全局变量
    boolean useGlobalVar=false;
    Label label;
    private int iRegisterNum=0;
    private int fRegisterNum=0;
    //整型参数
    ArrayDeque<Argument> iArgRegister;
    //浮点参数
    ArrayDeque<Argument> fArgRegister;

    public Function(FunctionType functionType, Module parent, int linkage, String name, boolean isLibFunction,boolean useGlobalIdent,boolean isLeaf) {
        super(functionType, ValueType.FunctionVal,0, Linkage.ExternalLinkage,name);
        this.parent=parent;
        this.isLibFunction=isLibFunction;
        this.linkage=linkage;
        this.isLeaf=isLeaf;
        this.useGlobalVar=useGlobalIdent;
        numArgs=functionType.getNumParams();
        setSubClassData(functionType.getNumParams());
        if(parent!=null){
            parent.addFunction(name,this);
        }
        returnType=functionType.getParam(0);
        subClassData=0;
        setName(name);
    }

    //初始化参数
    public void initialArgument(BasicBlock block){
        FunctionType functionType = (FunctionType) getValueType();
        if(numArgs>0){
            arguments=new ArrayList<>();
            Function function=this;
            ArrayDeque<Argument> argUseStack=new ArrayDeque<>();
            if(!isLibFunction){
                FunctionTb funcTb = symbolTable.getFunction(function.getName());
                ArrayList<Ident> parameters=funcTb.getParams();
                functionType.operateArgument(MyFunctionInterface.createProcessor((type, index) -> {
                    Ident ident = parameters.get(index);
                    String name=ident.getName();
                    arguments.add(getName(name));
                    Argument argument=new Argument(type,arguments.getLast(),function,index);
                    argument.setArg(true);
                    if(args==null){
                        args=new ArrayList<>();
                    }
                    args.add(argument);
                    block.addSSA(name,argument);
                    return false;
                }));
            }
            else
                functionType.operateArgument(MyFunctionInterface.createProcessor((type, index) -> {
                    String name="arg"+index;
                    arguments.add(getName(name));
                    Argument arg=new Argument(type,arguments.getLast(),function,index);
                    if(args==null){
                        args=new ArrayList<>();
                    }
                    args.add(arg);
                    arg.setArg(true);
                    block.addSSA(name,arg);
                    return false;
                }));
            //确定参数使用的是栈空间的话，看他是哪一个栈空间的值
            int useStackSpaceIndex=0;
            for(Argument arg:args){
                if(arg.type instanceof PointerType||arg.type instanceof ArrayType||arg.type instanceof IntegerType){
                    if(iRegisterNum>=8){
                        argUseStack.push(arg);
                    }
                    else {
                        arg.setRegisterId(Register.a0+iRegisterNum);
                        if(iArgRegister==null){
                            iArgRegister=new ArrayDeque<>();
                        }
                        iArgRegister.push(arg);
                        iRegisterNum++;
                    }
                }
                else{
                    if(fRegisterNum>=8){
                        argUseStack.push(arg);
                    }
                    else{
                        arg.setRegisterId(Register.fa0+fRegisterNum);
                        if(fArgRegister==null){
                            fArgRegister=new ArrayDeque<>();
                        }
                        fArgRegister.push(arg);
                        fRegisterNum++;
                    }
                }
            }
            while(!argUseStack.isEmpty()){
                Argument arg=argUseStack.pop();
                arg.setIndex(useStackSpaceIndex++);
            }
        }
    }

    public ArrayDeque<Argument> getfArgRegister() {
        return fArgRegister;
    }

    public ArrayDeque<Argument> getiArgRegister() {
        return iArgRegister;
    }

    public int getIRegisterNum() {
        return iRegisterNum;
    }

    public int getFRegisterNum() {
        return fRegisterNum;
    }

    public boolean isEntry(BasicBlock block){
        return block==entry;
    }

//    public Value visitVariable(Ident ident,String name){
//        if(!initialArgs)
//            initialArgument();
//        Value v=ident.getAddress();
//        if(v!=null)
//            return v;
//        v=parent.getGlobalVariable(name);
//        if(v!=null)
//            return v;
//        throw new IllegalArgumentException("找不到标识符"+name);
//    }

//    public Value getArgument(Scope scope, String name) {
//        if(!initialArgs)
//            initialArgument();
//        Ident ident=scope.getCurrentScopeIdent(name);
//        if(ident==null)
//            return null;
//        return ident.getAddress();
//    }

    //如果当前要删除的块是头尾节点，更新
    public void updateHeadOrTail(BasicBlock block){
        if(tail==block&&head==block){
            tail=null;
            head=null;
        }
        else if(head==block)
            head=head.nextBlock;
        else if(tail==block)
            tail=tail.preBlock;
    }

    //在target前插入block，仅改变链表关系，不改变def-use链
    public void addBlockBefore(BasicBlock block, BasicBlock target) {
        block.preBlock=target.preBlock;
        block.nextBlock=target;
        //更新基本块物理链表的头节点
        if(target.preBlock==null||head==tail){
            head=block;
        }
        //更新target的前一个块的nextBlock
        else {
            block.preBlock.nextBlock=block;
        }
        target.preBlock=block;
    }

    //往函数的末尾添加基本快
    public void addTail(BasicBlock block) {
        if(tail == null) {
            tail=block;
            head=block;
        }
        else if(head==tail){
            tail.nextBlock=block;
            head.preBlock=null;
            tail=block;
            tail.preBlock=head;
        }
        else {
            block.preBlock=tail;
            tail.nextBlock=block;
            tail=block;
        }
    }

    //工厂方法
    public static Function create(FunctionType functionType,int linkage,String name,Module parent,boolean isLibFunction,boolean isLeaf,boolean useGlobalIdent) {
        return new Function(functionType,parent,linkage,name,isLibFunction,useGlobalIdent,isLeaf);
    }

    public static Function create(FunctionType functionType,int linkage,String name,boolean isLibFunction,boolean isLeaf,boolean useGlobalIdent) {
        return new Function(functionType,null,linkage,name,isLibFunction,useGlobalIdent,isLeaf);
    }

    //获取新ssa名字
    public String getName(String name){
        return name+"."+varCounter.compute(name,(k,v)->v==null?1:v+1);
    }

    public boolean isLibFunction() {
        return isLibFunction;
    }

    public void setLibFunction(boolean libFunction) {
        isLibFunction = libFunction;
    }

    public BasicBlock getEntry() {
        return entry;
    }

    public void setEntry(BasicBlock entry) {
        this.entry = entry;
    }

    public int getBlockCounter(){
        return blockCounter++;
    }

    public int getTempCounter() {
        return tempCounter++;
    }

    //是否使用全局变量
    public boolean isUseGlobalVar() {
        return useGlobalVar;
    }

    //是否时叶子函数
    public boolean isLeaf() {
        return isLeaf;
    }

    public int getNumArgs() {
        return numArgs;
    }

    public BasicBlock getHead() {
        return head;
    }

    public BasicBlock getTail() {
        return tail;
    }

    public Label getLabel() {
        return label;
    }

    public void setLabel(Label label) {
        this.label = label;
    }

    public LLVMType getReturnType() {
        return returnType;
    }

    @Override
    public String printInform() {
        StringBuilder stringBuilder=new StringBuilder("define ");
        stringBuilder.append(returnType.printInform()).append(" @").append(getName()).append("(");
        FunctionType functionType=(FunctionType) getValueType();
        LLVMType[] types=functionType.getAllType();
        for(int i=1;i<types.length;i++){
            stringBuilder.append(types[i].printInform()).append(" %");
            stringBuilder.append(arguments.get(i-1));
            if(i!=types.length-1){
                stringBuilder.append(", ");
            }
        }
        stringBuilder.append("){");
        System.out.println(stringBuilder);
        BasicBlock waitToPrint=head;
        while(waitToPrint!=null){
            waitToPrint.printInform();
            waitToPrint=waitToPrint.nextBlock;
        }
        System.out.println("}");
        return null;
    }
}
