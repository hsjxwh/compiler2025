package ir.value.instruction.change;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
//整型符号扩展
public class SExtInst extends CastInst{
    SExtInst(Value value,LLVMType type, String name, BasicBlock insertAtEnd) {
        super(type, Opcode.SExt,value,name,insertAtEnd);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

    SExtInst(Value value,LLVMType type,  String name, Instruction insertBefore) {
        super(type, Opcode.SExt,value,name,insertBefore);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }
}
