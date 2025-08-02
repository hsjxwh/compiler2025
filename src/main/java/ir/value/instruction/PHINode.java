package ir.value.instruction;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.instruction.store.LoadInst;

public class PHINode extends Instruction{
    //当当前phinode事返回结果的时候，此标志为真，后续直接将值传送到a0或者fa0
    private boolean isReturn=false;
    /*
        第二个参数num是预期输入值的数量
        调用父类的构造函数的时候，操作数数量参数的位置传0的原因是phi节点不在构造函数增加来源，而是调用方法添加
    */
    int reservedSpace;
    PHINode(LLVMType type,String name,Instruction insertBefore) {
        super(type, Opcode.PHI,4,insertBefore);
        setName(name);
    }

    PHINode(LLVMType type,String name,BasicBlock insertAtEnd) {
        super(type,Opcode.PHI,4,insertAtEnd);
        setName(name);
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
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        int registerType=asm.Tool.getRegisterType(type);
        boolean shouldSetIsPhiFirst=false;
        //存储当前phiNode结果的空间
        VirtualRegister virtualRegister;
        if(isReturn){
            int registerId=registerType==0? Register.a0:Register.fa0;
            PhysicRegister physicRegister=AsmGenerate.pool.get(registerId);
            virtualRegister=new VirtualRegister(function.getVirRegister(),registerType,physicRegister,0,this);
            Distribute.distribute.put(registerId,virtualRegister);
        }
        //不是返回值的话存在栈空间，否则过程中可能因为其他值抢夺寄存器而导致数据丢失
        else{
            PhysicRegister fp=AsmGenerate.pool.get(Register.fp);
            virtualRegister=new VirtualRegister(function.getVirRegister(),registerType,fp,4,this);
            shouldSetIsPhiFirst=true;
            virtualRegister.isPhi=true;
        }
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
                VirtualRegister storeImm=new VirtualRegister(function.getVirRegister(),registerType,null,null);
                MachineInstruction preInst=Tool.loadImmToRegisterForPhi(machineBasicBlock,function,ImmPool.getImm(constant),storeImm,inst);
                Tool.insertBeforeJump(machineBasicBlock,inst,preInst);
                if(isReturn)
                    instruction=new MachineInstruction(machineBasicBlock,null,registerType==0?AsmOpcode.mv:AsmOpcode.fmv_s,virtualRegister,storeImm);
                else
                    instruction = new MachineInstruction(machineBasicBlock, null, registerType == 0 ? AsmOpcode.sw : AsmOpcode.fsw, storeImm, virtualRegister);
                preInst.insertNextInstruction(instruction);
            }
            //默认使用寄存器，因为即使在第二阶段分配的不是寄存器，它也会根据需要在前方或者后方插入对栈空间的处理
            else {
                VirtualRegister sourceVVirtualRegister= sourceV.getVirtualRegister();
                //只能是phi的情况她为空，不然都分析过了
                if(sourceVVirtualRegister==null){
                    if(!(sourceV instanceof PHINode))
                        throw new IllegalArgumentException("除了phonode，指令应该都解析过");
                    sourceVVirtualRegister=new VirtualRegister(function.getVirRegister(),Tool.getRegisterType(sourceV.getType()),sourceV);
                    sourceV.setVirtualRegister(sourceVVirtualRegister);
                }
                if(isReturn)
                    instruction=new MachineInstruction(machineBasicBlock,null,registerType==0?AsmOpcode.mv:AsmOpcode.fmv_s,virtualRegister,sourceV.getVirtualRegister());
                else
                    instruction = new MachineInstruction(machineBasicBlock, null, registerType == 0 ? AsmOpcode.sw : AsmOpcode.fsw, sourceV.getVirtualRegister(), virtualRegister);
                Tool.insertBeforeJump(machineBasicBlock,inst,instruction);
            }
            if(shouldSetIsPhiFirst&&!isReturn){
                instruction.setPhiFirst(true);
            }
        }
        setVirtualRegister(virtualRegister);
        return null;
    }

    public boolean isReturn() {
        return isReturn;
    }

    public void setReturn(boolean aReturn) {
        isReturn = aReturn;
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
