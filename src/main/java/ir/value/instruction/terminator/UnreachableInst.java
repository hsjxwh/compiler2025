package ir.value.instruction.terminator;

import ir.LLVMContext;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.instruction.Instruction;
//无法到达指令
public class UnreachableInst extends Instruction {
    UnreachableInst(LLVMContext context,Instruction insertBefore) {
        super(context.getVoidType(), Opcode.Unreachable,0,insertBefore);
    }
    UnreachableInst(LLVMContext context, BasicBlock insertAtEnd) {
        super(context.getVoidType(), Opcode.Unreachable,0,insertAtEnd);
    }

    public static UnreachableInst create(LLVMContext context,Instruction insertBefore) {
        return new UnreachableInst(context,insertBefore);
    }

    public static UnreachableInst create(LLVMContext context, BasicBlock insertAtEnd) {
        return new UnreachableInst(context,insertAtEnd);
    }
}
