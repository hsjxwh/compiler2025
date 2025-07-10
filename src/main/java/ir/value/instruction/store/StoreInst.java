package ir.value.instruction.store;

import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;

//存储指令
public class StoreInst extends Instruction {
    //对齐方式
    private final int alignment;

    /*
        value代表要存储的类型
     */
    public StoreInst(Value value, Value addr, Instruction insertBefore) {
        super(value.getType().getLlvmContext().getVoidType(), Opcode.Store, 2, insertBefore);
        setOperandForBinaryOperator(value, addr);
        alignment = value.getType().getAlignment();
    }

    public StoreInst(Value value, Value addr, BasicBlock insertAtEnd) {
        super(value.getType().getLlvmContext().getVoidType(), Opcode.Store, 2, insertAtEnd);
        setOperandForBinaryOperator(value, addr);
        alignment = value.getType().getAlignment();
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        Value addr=getOperand(1);
        if(value instanceof LoadInst||value instanceof PHINode)
            return "store " +value.getType().printInform()+" %"+value.getName()+", "+addr.getType().printInform()+" %"+addr.getName();
        else
            return "store " +value.getType().printInform()+" "+value.printInform()+", "+addr.getType().printInform()+" %"+addr.getName();
    }
}
