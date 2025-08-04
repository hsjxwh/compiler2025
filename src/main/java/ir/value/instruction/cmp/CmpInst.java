package ir.value.instruction.cmp;

import asm.*;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;
import ir.value.instruction.Instruction;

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
    public void checkIfCanSimplify() {
        Value left = getOperand(0);
        Value right=getOperand(1);
        ConstantInt res;
        //如果左右操作数都是整数，那么可以优化
        if(left instanceof Constant&&right instanceof Constant){
            if(getOpcode()==Opcode.FCmp){
                res= tool.Tool.getFCompare((ConstantFloat) left,(ConstantFloat) right,subClassData);
            }
            else{
                res=tool.Tool.getIBinaryRes((ConstantInt) left,(ConstantInt) right,subClassData);
            }
            replaceAllUsesWith(res);
            removeInstruction();
        }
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

    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block,MachineInstruction preInstruction) {
        //获取操作数
        Value value1=getOperand(0);
        Value value2=getOperand(1);
        Operand operand1= Tool.getOperand(function,value1);
        Operand operand2=Tool.getOperand(function,value2);
        VirtualRegister storeOperand1=null;
        VirtualRegister storeOperand2=null;
        MachineInstruction loadOperand1=null;
        MachineInstruction loadOperand2=null;
        //操作数寄存器类型
        int registerType=Compare.isFComp(subClassData)?1:0;
        //比较结果一定是整数
        VirtualRegister res=new VirtualRegister(function.getVirRegister(), 0,this);
        //经存放结果的寄存器作为当前指令的虚拟寄存器
        setVirtualRegister(res);
        AsmGenerate.ssaMap.put(this,res);
        //如果操作数是立即数，需要将立即数加载到寄存器当中
        if(operand1 instanceof Imm imm){
           if(imm.getConstant()!=null&&imm.getConstant().getVirtualRegister()!=null){
               operand1=imm.getConstant().getVirtualRegister();
            }
           else{
                storeOperand1=new VirtualRegister(function.getVirRegister(),registerType,value1);
                //整数寄存器只设置了一个专用用来栈空间，因此整数只有一个操作数能用专门的临时寄存器t6
                loadOperand1=Tool.loadImmToRegister(function,block,imm,storeOperand1,preInstruction,true);
                preInstruction=loadOperand1;
                operand1=storeOperand1;
            }
        }
        if(operand2 instanceof Imm imm){
            if(imm.getConstant()!=null&&imm.getConstant().getVirtualRegister()!=null){
                operand2=imm.getConstant().getVirtualRegister();
            }
            else{
                storeOperand2=new VirtualRegister(function.getVirRegister(),registerType,value2);
                loadOperand2=Tool.loadImmToRegister(function,block,imm,storeOperand2,preInstruction,false);
                preInstruction=loadOperand2;
                operand2=storeOperand2;
            }
        }
        //比较指令
        MachineInstruction instruction;
        if(registerType==0){
            instruction=Tool.getICmpInstruction(block,res,operand1,operand2,subClassData);
        }
        else{
            instruction=Tool.getFCmpInstruction(block,res,operand1,operand2,subClassData);
        }
        if(preInstruction!=null){
            preInstruction.setNextInstruction(instruction);
        }
        else if(block.getFirstInstruction()==null)
            block.setFirstInstruction(instruction);
        return instruction;
    }

    @Override
    public int getDataSize() {
        return 4;
    }
}
