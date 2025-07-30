package ir.value.instruction.cmp;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;

//整数比较
public class ICmpInst extends CmpInst{
    ICmpInst(int compare, Value leftV, Value rightV,String name, BasicBlock destinationBlock) {
        super(leftV.getType().getLlvmContext().getInt1(), Opcode.ICmp, compare, leftV, rightV, name==null?"":name, destinationBlock);
    }

    ICmpInst(int compare, Value leftV, Value rightV, String name, Instruction insertBefore) {
        super(leftV.getType().getLlvmContext().getInt1(),Opcode.ICmp,compare,leftV,rightV,name==null?"":name,insertBefore,null);
    }

    ICmpInst(int compare,Value leftV,Value rightV,String name){
        super(leftV.getType().getLlvmContext().getInt1(),Opcode.ICmp,compare,leftV,rightV,name==null?"":name,null,null);
    }
}
