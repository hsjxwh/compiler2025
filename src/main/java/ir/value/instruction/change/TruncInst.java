package ir.value.instruction.change;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
//整型截断指令
public class TruncInst extends CastInst{
    TruncInst(Value value,LLVMType type, String name, BasicBlock insertAtEnd) {
        super(type, Opcode.Trunc,value,name,insertAtEnd);
        if(!castIsValid(value,type,getOpcode())){
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

    TruncInst(Value value,LLVMType type, String name, Instruction insertBefore) {
        super(type, Opcode.Trunc, value, name, insertBefore);
        if (!castIsValid(value, type, getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }
}
