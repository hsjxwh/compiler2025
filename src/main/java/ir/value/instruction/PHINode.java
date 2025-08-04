package ir.value.instruction;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;

public class PHINode extends Instruction{
    /*
        第二个参数num是预期输入值的数量
        调用父类的构造函数的时候，操作数数量参数的位置传0的原因是phi节点不在构造函数增加来源，而是调用方法添加
    */
    int reservedSpace;
    PHINode(LLVMType type,String name,Instruction insertBefore) {
        super(type, Opcode.PHI,4,insertBefore);
        setName(name);
        insertBefore.getParent().addPhiNode(this);
    }

    PHINode(LLVMType type,String name,BasicBlock insertAtEnd) {
        super(type,Opcode.PHI,4,insertAtEnd);
        setName(name);
        insertAtEnd.addPhiNode(this);
    }

    //加入值来源，当控制流从block来的时候，phi的结果是value
    public void addIncoming(Value value, BasicBlock block) {
        initOperand(block,value);
    }

    //获取来源个数
    public int sourceNum(){
        return numberUseOperate/2;
    }

    public static PHINode create(LLVMType type,String name,Instruction insertBefore) {
        return new PHINode(type,name,insertBefore);
    }

    public static PHINode create(LLVMType type,String name,BasicBlock insertAtEnd) {
        return new PHINode(type,name,insertAtEnd);
    }

    @Override
    public void checkIfCanSimplify() {
        if(numberUseOperate==0)
            return;
        Value firstV=getOperand(1);
        if(numberUseOperate==4&&(getOperand(1)==this||getOperand(3)==this)){
            getParent().removePhiNode(this);
            Value realV;
            if(getOperand(1)==this){
                getUse(1).removeFromList();
                realV=getOperand(3);
            }
            else{
                getUse(3).removeFromList();
                realV=getOperand(1);
            }
            numberUseOperate=0;
            removeInstruction();
            replaceAllPhiUsesWith(realV);
        }
        for(int i=1,len=numberUseOperate/2;i<len;i++){
            Value sourceValue=getOperand(2*i+1);
            if(sourceValue!=firstV){
                break;
            }
            //所有值相等则替换
            if(i==len-1){
                numberUseOperate=0;
                getParent().removePhiNode(this);
                replaceAllPhiUsesWith(firstV);
                removeInstruction();
            }
        }
    }

    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        int registerType=asm.Tool.getRegisterType(type);
        //存储当前phiNode结果的空间
        VirtualRegister virtualRegister;
        PhysicRegister fp=AsmGenerate.pool.get(Register.s0);
        virtualRegister=new VirtualRegister(function.getVirRegister(),registerType,fp,4,this);
        virtualRegister.isPhi=true;
        for(int i=0,len=numberUseOperate/2;i<len;i++){
            BasicBlock basicBlock=(BasicBlock)getOperand(i*2);
            MachineBasicBlock machineBasicBlock=basicBlock.getMachineBasicBlock();
            if(machineBasicBlock==null){
                machineBasicBlock=new MachineBasicBlock(function,".L"+basicBlock.getName()+"_"+function.getName());
                basicBlock.setMachineBasicBlock(machineBasicBlock);
            }
            Value sourceV=getOperand(i*2+1);
            MachineInstruction inst=machineBasicBlock.getEndInstruction();
            MachineInstruction instruction;
            //注意这里直接默认了存到了寄存器,第二阶段会自己分配空间类型来插入将栈空间的数据加载到寄存器的指令
            if(sourceV instanceof Constant constant){
                VirtualRegister storeImm;
                if(sourceV.getVirtualRegister()==null){
                    storeImm=new VirtualRegister(function.getVirRegister(),registerType,null,sourceV);
                    MachineInstruction preInst=Tool.loadImmToRegisterForPhi(machineBasicBlock,function,ImmPool.getImm(constant),storeImm,inst);
                    Tool.insertBeforeJump(machineBasicBlock,inst,preInst);
                    instruction = new MachineInstruction(machineBasicBlock, null, registerType == 0 ? AsmOpcode.sw : AsmOpcode.fsw, storeImm, virtualRegister);
                    preInst.insertNextInstruction(instruction);
                    sourceV.setVirtualRegister(storeImm);
                }
                else{
                    storeImm=sourceV.getVirtualRegister();
                    instruction = new MachineInstruction(machineBasicBlock, null, registerType == 0 ? AsmOpcode.sw : AsmOpcode.fsw, storeImm, virtualRegister);
                    Tool.insertBeforeJump(machineBasicBlock,inst,instruction);
                }
            }
            //默认使用寄存器，因为即使在第二阶段分配的不是寄存器，它也会根据需要在前方或者后方插入对栈空间的处理
            else {
                VirtualRegister sourceVVirtualRegister= sourceV.getVirtualRegister();
                if(sourceVVirtualRegister==null){
                    sourceVVirtualRegister=new VirtualRegister(function.getVirRegister(),Tool.getRegisterType(sourceV.getType()),sourceV);
                    sourceV.setVirtualRegister(sourceVVirtualRegister);
                }
                instruction = new MachineInstruction(machineBasicBlock, null, registerType == 0 ? AsmOpcode.sw : AsmOpcode.fsw, sourceV.getVirtualRegister(), virtualRegister);
                Tool.insertBeforeJump(machineBasicBlock,inst,instruction);
            }
            instruction.setPhiFirst(true);
        }
        setVirtualRegister(virtualRegister);
        return null;
    }

    @Override
    public int getDataSize() {
        return 4;
    }

    @Override
    public String printInform() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("%").append(getName()).append(" =  phi ").append(getType().printInform()).append(" ");
        Value[] values=getOperandValuesList();
        for(int i=0;i<numberUseOperate;i+=2){
            Value value=values[i+1];
            stringBuilder.append(" [ %").append(values[i].getName()).append(", ");
            if(value instanceof Instruction)
                stringBuilder.append("%").append(value.getName());
            else
                stringBuilder.append(value.printInform());
            stringBuilder.append(" ]");
            if(i!=values.length-2)
                stringBuilder.append(", ");
        }
        return stringBuilder.toString();
    }


}
