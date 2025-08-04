package ir.value.instruction.terminator;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.ConstantInt;
import ir.value.instruction.Instruction;

//条件分支指令，
/*
    需要注意创造终止指令的时候，
        如果后继块已经有了一个前驱块，那么需要修改它的string-value关系
        也就是将string对应的value替换成PHINode指令

*/
public class BranchInst extends Instruction {
    /*
        当前所属快所携带的返回值
        不为null则说明由返回值
        主要用于所有return语句都跳转到当前结构的结束块，比如函数的结束快，if..else..的结束块和while..的结束块
        而不是直接跳转到函数的结束块
    */
    Value value=null;
    /*
         ifTrue:分支跳转的目标基本块，用于无条件跳转或者条件为真时跳转
         ifFalse：条件为假的体哦阿健
         cond：分支条件
    */
    //无条件分支
    BranchInst(BasicBlock ifTrue,Instruction insertBefore) {
        super(ifTrue.getType().getLlvmContext().getVoidType(), Opcode.Br,1,insertBefore);
        setOperandForUnaryOperator(ifTrue);
    }

    //条件分支
    BranchInst(BasicBlock ifTrue, BasicBlock ifFalse, Value cond,Instruction insertBefore) {
        super(ifTrue.getType().getLlvmContext().getVoidType(), Opcode.Br,3,insertBefore);
        initOperand(cond,0);
        initOperand(ifTrue,1);
        initOperand(ifFalse,2);
    }

    //无条件分支
    BranchInst(BasicBlock ifTrue,BasicBlock insertAtEnd){
        super(ifTrue.getType().getLlvmContext().getVoidType(), Opcode.Br,1,insertAtEnd);
        setOperandForUnaryOperator(ifTrue);
    }

    //条件分支
    BranchInst(BasicBlock ifTrue,BasicBlock ifFalse,Value cond,BasicBlock insertAtEnd) {
        super(ifTrue.getType().getLlvmContext().getVoidType(), Opcode.Br,3,insertAtEnd);
        initOperand(cond,0);
        initOperand(ifTrue,1);
        initOperand(ifFalse,2);
    }

    //拷贝构造函数
    BranchInst(BranchInst copy){
        super(copy.type.getLlvmContext().getVoidType(),Opcode.Br,copy.getNumberUseOperate()>1?3:1,(BasicBlock) copy.getOperand(copy.getNumberUseOperate()-1));
        initOperand(copy.getOperand(0),0);
        int num=copy.getNumberUseOperate();
        if(num==3){
            initOperand(copy.getOperand(1),1);
            initOperand(copy.getOperand(2),2);
        }
        else if(num!=1)
            throw new IllegalArgumentException("条件分支只能有一个或三个操作数");
        setSubClassId(copy.getSubClassId());
    }

    //无条件跳转
    public static BranchInst create(BasicBlock ifTrue,Instruction insertBefore) {
        return new BranchInst(ifTrue,insertBefore);
    }

    public static BranchInst create(BasicBlock ifTrue,BasicBlock insertAtEnd){
        return new BranchInst(ifTrue,insertAtEnd);
    }

    //条件跳转
    public static BranchInst create(BasicBlock ifTrue,BasicBlock ifFalse,Value cond,Instruction insertBefore) {
        return new BranchInst(ifTrue,ifFalse,cond,insertBefore);
    }

    public static BranchInst create(BasicBlock ifTrue,BasicBlock ifFalse,Value cond,BasicBlock insertAtEnd) {
        return new BranchInst(ifTrue,ifFalse,cond,insertAtEnd);
    }

    public Value getValue() {
        return value;
    }

    public void setValue(Value value) {
        this.value = value;
    }

    //展示不处理，后续优化
//    @Override
//    public void checkIfCanSimplify() {
//        //条件分支
//        if(numberUseOperate==3){
//            numberUseOperate=1;
//            int cond=((ConstantInt)getOperand(0)).getValue();
//            getUse(0).removeFromList();
//            if(cond!=0){
//                initOperand(getOperand(2),0);
//                getUse(1).removeFromList();
//            }
//            else{
//                initOperand(getOperand(1),0);
//                getUse(2).removeFromList();
//            }
//        }
//    }

    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        //无条件分支
        MachineInstruction lastInstruction=null;
        if(numberUseOperate==1){
            BasicBlock basicBlock=(BasicBlock) getOperand(0);
            //下一个要写的块是当前要跳转的块的话，不用写跳转指令
            if(basicBlock.preBlock.getMachineBasicBlock()==block)
                return null;
            Label label= Tool.getBlockVLabel(basicBlock);
            lastInstruction=new MachineInstruction(block,null, AsmOpcode.j,label);
            if(preInstruction!=null){
                preInstruction.setNextInstruction(lastInstruction);
            }
            else if(block.getFirstInstruction()==null)
                block.setFirstInstruction(lastInstruction);
            if(block.getEndInstruction()!=null){
                Tool.makePhiBeforeJump(block,lastInstruction);
            }
        }
        //条件分支
        else {
            Value cond=getOperand(0);
            Operand operand=Tool.getOperand(function,cond);
            if(operand instanceof Imm imm){
                PhysicRegister t6=AsmGenerate.pool.get(Register.t6);
                MachineInstruction instruction=new MachineInstruction(block,null,AsmOpcode.li,t6,imm);
                if(preInstruction!=null){
                    preInstruction.setNextInstruction(instruction);
                }
                else if(block.getFirstInstruction()==null)
                    block.setFirstInstruction(instruction);
                preInstruction=instruction;
                operand=t6;
            }
            Label trueLabel=Tool.getBlockVLabel((BasicBlock) getOperand(1));
            BasicBlock basicBlock=(BasicBlock) getOperand(2);
            Label falseLabel=Tool.getBlockVLabel((BasicBlock) getOperand(2));
            MachineInstruction jump1;
            if(cond.getSubClassData()== Compare.FNEQ||cond.getSubClassData()==Compare.EQ){
                jump1=new MachineInstruction(block,null,AsmOpcode.beqz,operand,trueLabel);
            }
            else{
                jump1=new MachineInstruction(block,null,AsmOpcode.bnez,operand,trueLabel);
            }
            if(preInstruction!=null){
                preInstruction.setNextInstruction(jump1);
            }
            else if(block.getFirstInstruction()==null)
                block.setFirstInstruction(jump1);
            if(block.getEndInstruction()!=null)
                Tool.makePhiBeforeJump(block,jump1);
            if(basicBlock.preBlock.getMachineBasicBlock()==block)
                return jump1;
            lastInstruction=new MachineInstruction(block,null,AsmOpcode.j,falseLabel);
            jump1.setNextInstruction(lastInstruction);
        }
        return lastInstruction;
    }

    @Override
    public String printInform() {
        Value[] values=getOperandValuesList();
        String res;
        if(values.length==1){
            res="br label %"+values[0].getName();
        }
        else{
            res="br "+values[0].getType().printInform()+" %"+values[0].getName()+",label %"+values[1].getName()+",label %"+values[2].getName();
        }
        if(value!=null){
            if(value instanceof Instruction){
                res+=" "+value.getType().printInform()+" %"+value.getName();
            }
            else{
                res+=" "+value.getType().printInform()+" "+value.printInform();
            }
        }
        return res;
    }
}
