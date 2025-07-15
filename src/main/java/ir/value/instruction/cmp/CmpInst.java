package ir.value.instruction.cmp;

import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;
import ir.value.instruction.store.LoadInst;
import table.Type;
//比较指令基类
public class CmpInst extends Instruction {
    //flagSource课在后续用于浮点数优化，暂不实现
    CmpInst(LLVMType type, int opcode, int compare, Value leftV, Value rightV,String name, Instruction insertBefore,Instruction flagSource) {
        super(type,opcode,2,insertBefore);
        initOperand(leftV,0);
        initOperand(rightV,1);
        subClassData = compare;
        setName(name);
    }
    CmpInst(LLVMType type, int opcode, int compare, Value leftV, Value rightV, String name, BasicBlock insertAtEnd){
        super(type,opcode,2,insertAtEnd);
        initOperand(leftV,0);
        initOperand(rightV,1);
        subClassData = compare;
        setName(name);
    }

    //根据给定指令创建比较指令
    public static CmpInst create(int opcode,int compare,Value leftV,Value rightV,String name,Instruction insertBefore) {
        if(opcode== Opcode.FCmp){
            if(insertBefore!=null){
                return new FCmpInst(compare,leftV,rightV,name,insertBefore);
            }
            else{
                return new FCmpInst(null,compare,leftV,rightV,name);
            }
        }
        if(insertBefore!=null){
            return new ICmpInst(compare,leftV,rightV,name,insertBefore);
        }
        else
            return new ICmpInst(compare,leftV,rightV,name);

    }

    public static CmpInst create(int opcode,int compare,Value leftV,Value rightV,String name,BasicBlock insertAtEnd) {
        if(opcode== Opcode.FCmp){
            return new FCmpInst(compare,leftV,rightV,name,insertAtEnd);
        }
        return new ICmpInst(compare,leftV,rightV,name,insertAtEnd);
    }

    @Override
    public String printInform() {
        Value left = getOperand(0);
        Value right = getOperand(1);
        if((left instanceof Instruction)&&(right instanceof Instruction)){
            return "%"+getName()+" = "+Opcode.getOperate(getOpcode())+" "+ Compare.getOperate(getSubClassData())+" "+left.getType().printInform()+" %"+left.getName()+", %"+right.getName();
        }
        else if(left instanceof Instruction){
            return "%"+getName()+" = "+Opcode.getOperate(getOpcode())+" "+ Compare.getOperate(getSubClassData())+" "+left.getType().printInform()+" %"+left.getName()+", "+right.printInform();
        }
        else if(right instanceof Instruction){
            return "%"+getName()+" = "+Opcode.getOperate(getOpcode())+" "+ Compare.getOperate(getSubClassData())+" "+left.getType().printInform()+" "+left.printInform()+", %"+right.getName();
        }
        else{
            return "%"+getName()+" = "+Opcode.getOperate(getOpcode())+" "+ Compare.getOperate(getSubClassData())+" "+left.getType().printInform()+" "+left.printInform()+", "+right.printInform();
        }
    }
}
