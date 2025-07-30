package ir.value.instruction.change;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.ConstantFloat;
import ir.value.instruction.Instruction;

//浮点数向整数转换
public class FPToSIInst extends CastInst {
    FPToSIInst(Value value,LLVMType type, String name, Instruction insertBefore) {
        super(type, Opcode.FPToInt,value,name,insertBefore);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

    FPToSIInst(Value value,LLVMType type, String name, BasicBlock insertAtEnd) {
        super(type, Opcode.FPToInt,value,name,insertAtEnd);
        if(!castIsValid(value,type,getOpcode())) {
            throw new IllegalArgumentException("整形截断类型不合法");
        }
    }

}
