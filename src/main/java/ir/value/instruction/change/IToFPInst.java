package ir.value.instruction.change;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.ConstantInt;
import ir.value.instruction.Instruction;

//整数转浮点
public class IToFPInst extends CastInst {
    IToFPInst(Value value,LLVMType type,  String name, Instruction insertBefore) {
        super(type, Opcode.IntToFP,value,name,insertBefore);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

    IToFPInst(Value value,LLVMType type,  String name, BasicBlock insertAtEnd) {
        super(type, Opcode.IntToFP,value,name,insertAtEnd);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }
}
