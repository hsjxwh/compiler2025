package ir.value.instruction.store;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
import ir.value.instruction.UnaryInstruction;

public class LoadInst extends UnaryInstruction {
    private final int alignment;
    /*
        type标识要加载的数据的类型
        value标要从中加载数据的内存地址，是PointerType类型
     */
    public LoadInst(LLVMType type, Value value, String name,Instruction insertBefore) {
        super(type,value, Opcode.Load,name,insertBefore);
        alignment = type.getAlignment();
    }

    public LoadInst(LLVMType type, Value value, String name, BasicBlock insertAtEnd) {
        super(type,value, Opcode.Load,name,insertAtEnd);
        alignment = type.getAlignment();
    }

    public int getAlignment() {
        return alignment;
    }

    @Override
    public String printInform() {
        Value address=getOperand(0);
        return "%"+getName()+" = load "+getType().printInform()+", "+address.getType().printInform()+" %"+address.getName();
    }
}
