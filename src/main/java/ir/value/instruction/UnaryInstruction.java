package ir.value.instruction;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;
import ir.value.function.Argument;
import ir.value.instruction.change.CastInst;

//一个操作数在操作数列表的指令类
public class UnaryInstruction extends Instruction{
    protected UnaryInstruction(LLVMType type, Value value, int iType, String name,Instruction instruction) {
        super(type,iType,1,instruction);
        if(value!=null)
            setOperandForUnaryOperator(value);
        setName(name);
    }

    protected UnaryInstruction(LLVMType type, Value value, int iType, String name,BasicBlock basicBlock) {
        super(type,iType,1,basicBlock);
        if(value!=null)
            setOperandForUnaryOperator(value);
        setName(name);
    }

    @Override
    public void checkIfCanSimplify() {
        Constant res;
        Value value=getOperand(0);
        if(value instanceof ConstantFloat){
            res=tool.Tool.getFUnaryRes((ConstantFloat) value,getOpcode());
        }
        else{
            res=tool.Tool.getIUnaryRes((ConstantInt) value,getOpcode());
        }
        replaceAllUsesWith(res);
        removeInstruction();
    }

    public static Instruction create(int op, Value value, String name, Instruction insertBefore){
        return new UnaryInstruction(value.getType(),value,op,name,insertBefore);
    }

    public static Instruction create(int op,Value value,String name,BasicBlock insertAtEnd){
        return new UnaryInstruction(value.getType(),value,op,name,insertAtEnd);
    }

    //取反操作，sysy仅支持对条件表达式取反
    public static Instruction createNot(Value value,String name,BasicBlock insertAtEnd){
        return new UnaryInstruction(value.getType().getLlvmContext().getInt1(), value, Opcode.Not,name,insertAtEnd);
    }

    public static Instruction createNot(Value value,String name,Instruction insertBefore){
        return new UnaryInstruction(value.getType().getLlvmContext().getInt1(), value, Opcode.Not,name,insertBefore);
    }

    //浮点数取负操作
    public static Instruction createFNeg(Value value, String name, BasicBlock insertAtEnd) {
        return new UnaryInstruction(value.getType(), value, Opcode.FNeg, name, insertAtEnd);
    }

    public static Instruction createFNeg(Value value, String name, Instruction insertBefore) {
        return new UnaryInstruction(value.getType(), value, Opcode.FNeg, name, insertBefore);
    }

    //整数取负
    public static Instruction createINeg(Value value, String name, BasicBlock insertAtEnd) {
        return new UnaryInstruction(value.getType(),value,Opcode.Neg,name,insertAtEnd);
    }

    public static Instruction createINeg(Value value, String name, Instruction insertAtEnd) {
        return new UnaryInstruction(value.getType(),value,Opcode.Neg,name,insertAtEnd);
    }

    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        int registerType=asm.Tool.getRegisterType(type);
        VirtualRegister res=new VirtualRegister(function.getVirRegister(),registerType,this);
        setVirtualRegister(res);
        Value value=getOperand(0);
        Operand operand=asm.Tool.getOperand(function,value);
        VirtualRegister immRegister;
        MachineInstruction instruction;
        switch (getOpcode()){
            case Opcode.FNeg :
                if(operand instanceof Imm imm){
                    if(imm.getConstant()!=null&&imm.getConstant().getVirtualRegister()!=null){
                        immRegister=imm.getConstant().getVirtualRegister();
                    }else{
                        immRegister=new VirtualRegister(function.getVirRegister(),registerType,this);
                        MachineInstruction inst=asm.Tool.loadImmToRegister(function,block,imm,immRegister,preInstruction,true);
                        if(preInstruction!=null)
                            preInstruction.setNextInstruction(inst);
                        else
                            block.setFirstInstruction(inst);
                        preInstruction=inst;
                    }
                    operand=immRegister;
                }
                instruction=new MachineInstruction(block,res, AsmOpcode.fsgnjn_s,operand,operand);
                if(preInstruction!=null)
                    preInstruction.setNextInstruction(instruction);
                else
                    block.setFirstInstruction(instruction);
                break;
            case Opcode.Neg :
                instruction=asm.Tool.getIBinaryInstruction(function,block,preInstruction,res,AsmGenerate.pool.get(Register.zero),operand,Opcode.Sub );
                break;
            case Opcode.Not:
                instruction=asm.Tool.getIBinaryInstruction(function,block,preInstruction,res,operand,ImmPool.getImm(-1),Opcode.Xor);
                break;
            default:
                throw new ArithmeticException("一元操作数没有操作码"+getOpcode());
        }
        return instruction;
    }

    @Override
    public int getDataSize() {
        return 4;
    }

    @Override
    public String printInform() {
        StringBuilder sb=new StringBuilder();
        sb.append("%").append(name).append(" = ");
        Value value=getOperand(0);
        if(getOpcode()==Opcode.Neg){
            sb.append("neg i32 0,");
        }
        else if(getOpcode()==Opcode.FNeg){
            sb.append("fneg float ");
        }
        else if(getOpcode()==Opcode.Not){
            sb.append("not i1,");
        }
        else
            throw new IllegalArgumentException("没有找到指令身份码："+getOpcode());
        if(value instanceof Instruction instruction||value instanceof Argument)
            sb.append(value.getName());
        else{
            if(value instanceof ConstantInt)
                sb.append(((ConstantInt)value).getValue());
            else if(value instanceof ConstantFloat constantFloat)
                sb.append((constantFloat).getValue());
            else
                throw new IllegalArgumentException("错误的一元操作数");
        }
        return sb.toString();
    }


}
