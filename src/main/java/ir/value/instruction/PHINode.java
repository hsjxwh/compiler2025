package ir.value.instruction;

import asm.MachineBasicBlock;
import asm.MachineFunction;
import asm.MachineInstruction;
import asm.VirtualRegister;
import asm.identity.AsmOpcode;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.store.LoadInst;

public class PHINode extends Instruction{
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
        //首先检查不同来源的值是否值一致，一致的话，将所有使用当前phiNode节点的地方替换乘这个值
        boolean allSame=true;
        Value value=getOperand(1);
        for(int i=1,len=numberUseOperate/2;i<len;i++){
            if(getOperand(i*2+1)!=value){
                allSame=false;
                break;
            }
        }
        if(allSame){
            replaceAllPhiUsesWith(value);
            Instruction preIns=getPreInstruction();
            Instruction nextIns=getNextInstruction();
            if(preIns!=null)
                preIns.setNextInstruction(nextIns);
            if(nextIns!=null)
                nextIns.setPreInstruction(preIns);
            return null;
        }
        int registerType=asm.Tool.getRegisterType(type);
        //存储当前phiNode结果的地址
        VirtualRegister virtualRegister=new VirtualRegister(function.getVirRegister(),registerType,this);
        for(int i=0,len=numberUseOperate/2;i<len;i++){
            MachineBasicBlock machineBasicBlock=((BasicBlock)getOperand((Math.max(i-1,0))*2)).getMachineBasicBlock();
            Value sourceV=getOperand((Math.max(i-1,0))*2+1);
            MachineInstruction preIns=machineBasicBlock.getEndInstruction();
            //注意这里直接存到了栈空间里面,后续也许可以优化，根据需要存到寄存器还是栈空间
            MachineInstruction instruction=new MachineInstruction(block,null, registerType==0?AsmOpcode.sw:AsmOpcode.fsw,sourceV.getVirtualRegister(),virtualRegister);
            preIns.setNextInstruction(instruction);
        }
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
