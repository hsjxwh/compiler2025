package ir.value.instruction;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.GlobalStore;
import ir.SmallVector;
import ir.identity.Opcode;
import ir.type.FloatType;
import ir.type.FunctionType;
import ir.type.IntegerType;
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
                        throw new IllegalArgumentException("函数" + function.getName() + "的第" + (i+1) + "个实参的类型不符合要求");
                    initOperand(v,i+1);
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
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        int argsNum=numberUseOperate-1;
        //初始化工具类中浮点参数和整数参数的个数,还有参数所使用的栈空间的大小
        Tool.iRegisterNum=0;
        Tool.fRegisterNum=0;
        //调用函数的时候需要把每个参数放在寄存器中或者栈空间中
        for(int i=1;i<=argsNum;i++){
            Value v=getOperand(i);
            //将数据放到指定参数位置当中
            preInstruction = asm.Tool.getArgRegister(function,block,v,preInstruction);
        }
        MachineInstruction storeReturnVToRegister=null;
        VirtualRegister storeResultRegister=null;
        int returnType=-1;
        //有使用者的时候需要立即将函数调用完之后存在a0或者fa0的返回值保存到storeResultRegister
        if(getUsedHead()!=null){
            PhysicRegister fp=AsmGenerate.pool.get(Register.fp);
            if(getReturnType() instanceof IntegerType){
                storeResultRegister=new VirtualRegister(function.getVirRegister(),0,this);
                returnType=0;
            }
            else if(getReturnType() instanceof FloatType){
                storeResultRegister=new VirtualRegister(function.getVirRegister(),1,this);
                returnType=1;
            }
        }
        Function callFunc=(Function)getOperand(0);
        MachineInstruction call=new MachineInstruction(block,null, AsmOpcode.call,Tool.getFuncLabel(callFunc));
        if(preInstruction!=null){
            preInstruction.setNextInstruction(call);
        }
        else
            block.setFirstInstruction(call);
        //默认放在寄存器，后续需要调整
        if(storeResultRegister!=null){
            VirtualRegister virtualRegister;
            PhysicRegister physicRegister;
            if(returnType==0) {
                physicRegister=AsmGenerate.pool.get(Register.a0);
                virtualRegister=new VirtualRegister(function.getVirRegister(),0,physicRegister,this);
                storeReturnVToRegister = new MachineInstruction(block, null, AsmOpcode.mv, storeResultRegister, virtualRegister);

            }
            else {
                physicRegister=AsmGenerate.pool.get(Register.fa0);
                virtualRegister=new VirtualRegister(function.getVirRegister(),0,physicRegister,this);
                storeReturnVToRegister = new MachineInstruction(block, null, AsmOpcode.fmv_s, storeResultRegister, virtualRegister);
            }
            storeReturnVToRegister.isSaveCall =true;
            setVirtualRegister(storeResultRegister);
            call.setNextInstruction(storeReturnVToRegister);
        }
        return storeReturnVToRegister==null?call:storeReturnVToRegister;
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
