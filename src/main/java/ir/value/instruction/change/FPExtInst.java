package ir.value.instruction.change;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
//浮点扩展
public class FPExtInst extends CastInst {
    FPExtInst(Value value,LLVMType type, String name, Instruction insertBefore) {
        super(type, Opcode.FPExt,value,name,insertBefore);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

    FPExtInst(Value value, LLVMType type, String name, BasicBlock insertAtEnd) {
        super(type, Opcode.FPExt,value,name,insertAtEnd);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }
}
