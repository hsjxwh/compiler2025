package ir.value.instruction.cmp;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;

public class FCmpInst extends CmpInst {
    FCmpInst(int compare, Value leftV,Value rightV,String name,Instruction insertBefore) {
        super(leftV.getType().getLlvmContext().getInt1(), Opcode.FCmp,compare,leftV,rightV,name==null?"":name,insertBefore,null);
    }

    FCmpInst(int compare, Value leftV, Value rightV, String name, BasicBlock basicBlock){
        super(leftV.getType().getLlvmContext().getInt1(),Opcode.FCmp,compare,leftV,rightV,name==null?"":name,basicBlock);
    }

    FCmpInst(Instruction flagSource,int compare, Value leftV, Value rightV,String name) {
        super(leftV.getType().getLlvmContext().getInt1(),Opcode.FCmp,compare,leftV,rightV,name==null?"":name,null,flagSource);
    }
}
