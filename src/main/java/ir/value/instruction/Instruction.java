package ir.value.instruction;

import asm.MachineBasicBlock;
import asm.MachineFunction;
import asm.MachineInstruction;
import ir.identity.Opcode;
import ir.identity.ValueType;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.use.User;

//指令中靠subClassId区分类型，类型LLVMType type存的是这条指令的返回值类型
public abstract class Instruction extends User {
    //指令所处基本块
    private BasicBlock parent=null;
    //此指令的前一条指令
    private Instruction preInstruction;
    //此指令的后一条治理那个
    private Instruction nextInstruction;
    int address=0;

    //同时将指令加在目标指令destinationInstruction的前面一句
    protected Instruction(LLVMType type, int subType, int numOps, Instruction destinationInstruction) {
        super(type, ValueType.InstructionVal+subType,numOps);
        if(destinationInstruction!=null){
            BasicBlock basicBlock=destinationInstruction.getParent();
            if(basicBlock==null)
                throw new IllegalArgumentException("目标指令需要处在一个基本块中");
            destinationInstruction.insertBefore(this);
        }
    }

    protected Instruction(LLVMType type, int subType,int numOps) {
        super(type,ValueType.InstructionVal+subType,numOps);
    }

    //同时将指令插入到目标基本块destinationBlock的末尾
    protected Instruction(LLVMType type,int subType,int numOps,BasicBlock destinationBlock) {
        super(type,ValueType.InstructionVal+subType,numOps);
        if(destinationBlock==null)
            throw new IllegalArgumentException("加入的代码块对象不能为null");
        destinationBlock.insertTail(this);
    }

    public BasicBlock getParent() {
        return parent;
    }

    //在当前指令之前插入指令
    public void insertBefore(Instruction insertBefore) {
        //等待被插入的指令如果已经有所属快，那么需要再它所在的指令链表移除它
        if(insertBefore.parent!=null){
            insertBefore.removeInstruction();
        }
        insertBefore.parent=parent;
        insertBefore.nextInstruction = this;
        insertBefore.preInstruction = preInstruction;
        if(preInstruction!=null){
            preInstruction.nextInstruction = insertBefore;
        }
        //更新头节点
        else if(parent!=null){
            parent.head=insertBefore;
        }
        preInstruction = insertBefore;
    }

    public static boolean isBinaryOp(int opcode) {
        return opcode>=Opcode.Add&&opcode<=Opcode.AShr||opcode>=Opcode.And&&opcode<=Opcode.Xor;
    }

    //在当前指令之后插入指令
    public void insertAfter(Instruction insertAfter) {
        if(insertAfter.parent!=null){
            insertAfter.removeInstruction();
        }
        insertAfter.parent=parent;
        insertAfter.preInstruction = this;
        insertAfter.nextInstruction = nextInstruction;
        if(nextInstruction!=null){
            nextInstruction.preInstruction = insertAfter;
        }
        else if(parent!=null){
            parent.tail=insertAfter;
        }
        nextInstruction = insertAfter;
    }

    //检测是否是终止指令
    public boolean isTerminator(int opcode){
        return opcode== Opcode.Ret||opcode==Opcode.Br||opcode==Opcode.Unreachable;
    }

    public boolean isTerminator(){
        return isTerminator(getOpcode());
    }

    //删除当前指令
    public void removeInstruction() {
        if(preInstruction!=null){
            preInstruction.nextInstruction = nextInstruction;
        }
        else if(parent!=null&&parent.head==this){
            parent.head=nextInstruction;
        }
        if(nextInstruction!=null){
            nextInstruction.preInstruction = preInstruction;
        }
        else if(parent!=null&&parent.tail==this){
            parent.tail=preInstruction;
        }
        preInstruction = null;
        nextInstruction = null;
        parent=null;
    }

    public abstract MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block,MachineInstruction preInstruction);

    public int getOpcode(){
        return getSubClassId()-ValueType.InstructionVal;
    }

    public void setParent(BasicBlock parent) {
        this.parent = parent;
    }

    public Instruction getPreInstruction() {
        return preInstruction;
    }

    public void setPreInstruction(Instruction preInstruction) {
        this.preInstruction = preInstruction;
    }

    public Instruction getNextInstruction() {
        return nextInstruction;
    }

    public void setNextInstruction(Instruction nextInstruction) {
        this.nextInstruction = nextInstruction;
    }

}
