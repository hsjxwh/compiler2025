package ir.value.instruction.terminator;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.LLVMContext;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.constant.ConstantInt;
import ir.value.instruction.Instruction;

//返回值指令
//指令本神不产生值，是一条终止指令
public class ReturnInst extends Instruction {
    //retV是返回值
    ReturnInst(ReturnInst returnInst) {
        super(returnInst.getType(),Opcode.Ret,returnInst.getNumberUseOperate());
        if(returnInst.numberUseOperate>0)
            initOperand(returnInst.getOperand(0),0);
        setSubClassData(getSubClassId());
    }

    ReturnInst(LLVMContext context, Value retV,Instruction insertBefore) {
        super(context.getVoidType(), Opcode.Ret,retV==null?0:1,insertBefore);
        if(retV!=null)
            initOperand(retV,0);
    }

    ReturnInst(LLVMContext context, Value retV, BasicBlock insertAtEnd) {
        super(context.getVoidType(), Opcode.Ret,retV==null?0:1,insertAtEnd);
        if(retV!=null)
            initOperand(retV,0);
    }

    ReturnInst(LLVMContext context, BasicBlock insertAtEnd) {
        super(context.getVoidType(), Opcode.Ret,0,insertAtEnd);
    }

    //创建返回值指令的工厂方法
    public static ReturnInst create(LLVMContext context,Value retV,BasicBlock insertAtEnd) {
        if(retV==null)
            return new ReturnInst(context,insertAtEnd);
        return new ReturnInst(context,retV,insertAtEnd);
    }

    public static ReturnInst create(LLVMContext context,BasicBlock insertAtEnd) {
        return new ReturnInst(context,insertAtEnd);
    }

    public static ReturnInst create(LLVMContext context,Value retV,Instruction insertBefore) {
        return new ReturnInst(context,retV,insertBefore);
    }

    //此时需要把sp，fp还有ra都复原
    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        Value value=getOperand(0);
        MachineInstruction storeReturnV=null;
        VirtualRegister virtualRegister;
        if(value instanceof Constant constant){
            if(value instanceof ConstantInt){
                virtualRegister=new VirtualRegister(function.getVirRegister(),0,AsmGenerate.pool.get(Register.a0),this);
            }
            else{
                virtualRegister=new VirtualRegister(function.getVirRegister(),1,AsmGenerate.pool.get(Register.fa0),this);
            }
            if(value.getVirtualRegister()!=null){
                VirtualRegister register=value.getVirtualRegister();
                storeReturnV=new MachineInstruction(block,null,AsmOpcode.mv,virtualRegister,register);
                if(preInstruction!=null)
                    preInstruction.setNextInstruction(storeReturnV);
                else if(block.getFirstInstruction()==null)
                    block.setFirstInstruction(storeReturnV);
            }
            else{
                storeReturnV=Tool.loadImmToRegister(function,block,ImmPool.getImm(constant),virtualRegister,preInstruction,true);
            }
        }
        //是phinode的时候已经提前处理了，我们并不需要特殊处理
        else if(value instanceof Instruction){
            virtualRegister=value.getVirtualRegister();
            int registerType=virtualRegister.getType();
            //默认放在了寄存器，后续需要优化
            if(registerType==0)
                storeReturnV=new MachineInstruction(block,null,AsmOpcode.mv,AsmGenerate.pool.get(Register.a0),virtualRegister);
            else
                storeReturnV=new MachineInstruction(block,null,AsmOpcode.fmv_s,AsmGenerate.pool.get(Register.fa0),virtualRegister);
            if(preInstruction!=null)
                preInstruction.setNextInstruction(storeReturnV);
            else if(block.getFirstInstruction()==null)
                block.setFirstInstruction(storeReturnV);
        }
        else
            throw new IllegalArgumentException("返回值雷总没考虑吧到");
        if(block.getEndInstruction()!=null)
            Tool.makePhiBeforeJump(block,storeReturnV);
        preInstruction=storeReturnV;
        //当返回值是一个phiNode节点的时候，返回值存储到a0/fa0指令在分配寄存器的时候处理生成，因为需要根据值在寄存器还是栈空间，还是一个立即数来操作
        PhysicRegister sp=AsmGenerate.pool.get(Register.sp);
        MachineInstruction restoreFp=new MachineInstruction(block,null,AsmOpcode.ld,AsmGenerate.pool.get(Register.s0),new VirtualRegister(function.getVirRegister(),0,sp,-16,null));
        MachineInstruction restoreRa=new MachineInstruction(block,null,AsmOpcode.ld,AsmGenerate.pool.get(Register.ra),new VirtualRegister(function.getVirRegister(),0,sp,-8,null));
        MachineInstruction restoreSp=new MachineInstruction(block,sp,AsmOpcode.addi,sp,null);
        MachineInstruction ret=new MachineInstruction(block,AsmOpcode.ret);
        preInstruction.setNextInstruction(restoreFp);
        restoreFp.setNextInstruction(restoreRa);
        function.setRestoreFp(restoreFp);
        restoreRa.setNextInstruction(restoreSp);
        restoreSp.setNextInstruction(ret);
        return ret;
    }

    @Override
    public String printInform() {
        if(numberUseOperate==0){
            return "ret void";
        }
        Value value=getOperand(0);
        if(value instanceof Instruction){
            return "ret "+value.getType().printInform()+" %"+value.getName();
        }
        else{
            return "ret "+value.getType().printInform()+" "+value.printInform();
        }
    }
}
