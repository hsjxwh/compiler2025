package ir.value.instruction;

import ir.GlobalStore;
import ir.SmallVector;
import ir.identity.Opcode;
import ir.type.FunctionType;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.function.Function;


public class CallInst extends Instruction{
    //调用有参数在指令构造方法
    CallInst(FunctionType functionType,Function function,SmallVector<Value> args,String name,Instruction insertBefore){
        super(functionType.getReturnType(), Opcode.Call,args.getSize()+1,insertBefore);
        init(functionType,function,args,name);
    }

    CallInst(FunctionType functionType, Function function, SmallVector<Value> args, String name, BasicBlock insertAtEnd){
        super(functionType.getReturnType(), Opcode.Call,args.getSize()+1,insertAtEnd);
        init(functionType,function,args,name);
    }
    //调用无参数在指令构造方法
    CallInst(FunctionType functionType, Function function, String name,Instruction insertBefore){
        super(functionType.getReturnType(),Opcode.Call,1,insertBefore);
        init(functionType,function,null,name);
    }

    CallInst(FunctionType functionType, Function function, String name, BasicBlock insertAtEnd){
        super(functionType.getReturnType(),Opcode.Call,1,insertAtEnd);
        init(functionType,function,null,name);
    }

    void init(FunctionType functionType,Function function,SmallVector<Value> args,String name){
        initOperand(function,0);
        if(args!=null){
            int len=args.getSize();
            int fixed=functionType.getNumParams();
            if(functionType.getSubClassData()==0&&len!=functionType.getNumParams())
                throw new IllegalArgumentException("函数"+function.getName()+"形参和实参数量对不上");
            else if(functionType.getSubClassData()==1&&len<functionType.getNumParams())
                throw new IllegalArgumentException("函数"+function.getName()+"形参和实参数量对不上");
            for(int i=0;i<args.getSize();i++){
                Value v=args.getElement(i);
                if(i<fixed){
                    LLVMType need=functionType.getParam(i+1);
                    LLVMType giveType=v.getType();
                    if(giveType==need)
                        initOperand(v,i+1);
                    else if(need.isInteger()&&giveType.isFloat()||need.isFloat()&&giveType.isInteger()){
                        if(need.isFloat()){
                            v=GlobalStore.irBuilder.createIToFP(need,v,String.valueOf(function.getTempCounter()));
                        }
                        else{
                            v= GlobalStore.irBuilder.createFPToSI(need,v,String.valueOf(function.getTempCounter()));
                        }
                        initOperand(v,i+1);
                    }
                    else
                        throw new IllegalArgumentException("参数类型不匹配");
                }
                else{
                    if(!v.type.isFirstClassType())
                        throw new IllegalArgumentException("函数" + function.getName() + "的第" + (i+1) + "个实参的类型不符合要求");throw new IllegalArgumentException("");
                }
            }
        }
        setName(name);
    }

    //无参函数调用工厂方法
    public static CallInst create(FunctionType functionType,Function function,String name,Instruction insertBefore){
        return new CallInst(functionType,function,name==null?"":name,insertBefore);
    }

    public static CallInst create(FunctionType functionType,Function function,String name,BasicBlock insertAtEnd){
        return new CallInst(functionType,function,name,insertAtEnd);
    }

    //有参函数调用工厂方法
    public static CallInst create(FunctionType functionType,Function function,SmallVector<Value> args,String name,Instruction insertBefore){
        return new CallInst(functionType,function,args,name,insertBefore);
    }

    public static CallInst create(FunctionType functionType,Function function,SmallVector<Value> args,String name,BasicBlock insertAtEnd){
        return new CallInst(functionType,function,args,name,insertAtEnd);
    }

    //获取返回值类型
    public LLVMType getReturnType(){
        if(numberUseOperate>=2){
            return getOperand(1).getType();
        }
        Function function=(Function) getOperand(0);
        FunctionType functionType=(FunctionType) function.getValueType();
        return functionType.getReturnType();
    }

    @Override
    public String printInform() {
        StringBuilder res= new StringBuilder("%"+getName() + " = call " + getReturnType().printInform() + " @" + getOperand(0).getName() + "(");
        if(numberUseOperate>=2){
            for(int i=1;i<numberUseOperate;i++){
                Value v=getOperand(i);
                if(v instanceof Instruction)
                    res.append(v.getType().printInform()).append(" %").append(v.getName());
                else
                    res.append(v.getType().printInform()).append(" ").append(v.printInform());
                if(i!=numberUseOperate-1)
                    res.append(", ");
            }
        }
        res.append(")");
        return res.toString();
    }

    //    //根据函数调用类创造调用函数指令的工厂方法
//    public static CallInst create(FunctionCallee functionCallee,String name,Instruction insertBefore){
//        return create(functionCallee.getType(),functionCallee.getFunction(),name==null?"":name,insertBefore);
//    }
//
//    public static CallInst create(FunctionCallee functionCallee,String name,BasicBlock insertAtEnd){
//        return create(functionCallee.getType(),functionCallee.getFunction(),name,insertAtEnd);
//    }

}
