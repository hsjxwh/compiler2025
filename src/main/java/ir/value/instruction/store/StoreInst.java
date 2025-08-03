package ir.value.instruction.store;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.GlobalVariable;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;

//存储指令
public class StoreInst extends Instruction {
    //对齐方式
    private final int alignment;

    /*
        value代表要存储的类型
     */
    public StoreInst(Value value, Value addr, Instruction insertBefore) {
        super(value.getType().getLlvmContext().getVoidType(), Opcode.Store, 2, insertBefore);
        setOperandForBinaryOperator(value, addr);
        alignment = value.getType().getAlignment();
    }

    public StoreInst(Value value, Value addr, BasicBlock insertAtEnd) {
        super(value.getType().getLlvmContext().getVoidType(), Opcode.Store, 2, insertAtEnd);
        setOperandForBinaryOperator(value, addr);
        alignment = value.getType().getAlignment();
    }

    //把寄存器数据存在栈空间中,地址只可能是全局表示符号的地址和局部数组的地址，而局部数组的地址需要用到gep指令，全局表示符则是一个标签，会先加载标签到寄存器当中
    //要存储的数据可能是一个立即数或者说是一条指令的结果，入股是指令的结果那么它一定是一条load指令或者说一条运算指令的结果
    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        //要存放的数据
        Value value=getOperand(0);
        //要存放到的地址
        Value addr=getOperand(1);
        //获取存放数据的类型
        int registerType=Tool.getRegisterType(value.getType());
        //将要存储到栈空间的值
        Operand operand=Tool.getOperand(function,value);
        VirtualRegister storeOperand=null;
        MachineInstruction storeVToRegister=null;
        //如果要存储的数据是立即数，那么需要先存放到寄存器当中，这样才能够将起存储到栈空间当中
        if(operand instanceof Imm imm){
            //将要存放要存储的立即数的寄存器
            storeOperand=new VirtualRegister(function.getVirRegister(),registerType,value);
            //将立即数存储到寄存器当中
            storeVToRegister=Tool.loadImmToRegister(function,block,imm,storeOperand,preInstruction,true);
            preInstruction=storeVToRegister;
            operand=storeOperand;
        }
        //如果不是全局标识符那么一定会是gep指令
        //不是全局标签就会是gep指令
        MachineInstruction load=null;
        //全局标识符需要先加载地址到寄存器当中
        if(addr instanceof GlobalVariable globalVariable){
            if(globalVariable.getVirtualRegister()==null){
                //获取全局标识符的标签的地址
                Label label=Tool.getGlobalVLabel(globalVariable);
                //地址一定是整数，要存放全局标识符地址的寄存器
                VirtualRegister storeAddress=new VirtualRegister(function.getVirRegister(),0,addr);
                //获取标签地址，存再寄存器storeAddress
                MachineInstruction getLabelAddress=new MachineInstruction(block,null, AsmOpcode.la,storeAddress,label);
                globalVariable.setVirtualRegister(storeAddress);
                //将数据存储到寄存器storeAddress的存储的地址的偏移量为0的位置
                load=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,operand,new VirtualRegister(function.getVirRegister(),0,storeAddress,0,addr));
                Tool.updateInstructionRel(block,preInstruction,getLabelAddress,load);
            }
            else{
                load=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,operand,new VirtualRegister(function.getVirRegister(),0,globalVariable.getVirtualRegister(),0,addr));
            }
        }
        else{
            load=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,operand,addr.getVirtualRegister());
            if(preInstruction!=null){
                preInstruction.setNextInstruction(load);
            }
            else if(block.getFirstInstruction()==null)
                block.setFirstInstruction(load);
        }
        return load;
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        Value addr=getOperand(1);
        if(value instanceof Instruction)
            return "store " +value.getType().printInform()+" %"+value.getName()+", "+addr.getType().printInform()+" %"+addr.getName();
        else
            return "store " +value.getType().printInform()+" "+value.printInform()+", "+addr.getType().printInform()+" %"+addr.getName();
    }
}
