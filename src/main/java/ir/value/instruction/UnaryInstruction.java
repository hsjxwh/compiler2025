package ir.value.instruction;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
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

    public static Instruction create(int op,Value value,String name,Instruction insertBefore){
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
