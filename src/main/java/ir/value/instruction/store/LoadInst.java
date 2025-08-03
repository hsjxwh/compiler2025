package ir.value.instruction.store;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Opcode;
import ir.type.ArrayType;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.GlobalVariable;
import ir.value.instruction.GetElementPtrInst;
import ir.value.instruction.Instruction;
import ir.value.instruction.UnaryInstruction;

public class LoadInst extends UnaryInstruction {
    private final int alignment;
    /*
        type标识要加载的数据的类型
        value标要从中加载数据的内存地址，是PointerType类型
     */
    public LoadInst(LLVMType type, Value value, String name,Instruction insertBefore) {
        super(type,value, Opcode.Load,name,insertBefore);
        alignment = type.getAlignment();
    }

    public LoadInst(LLVMType type, Value value, String name, BasicBlock insertAtEnd) {
        super(type,value, Opcode.Load,name,insertAtEnd);
        alignment = type.getAlignment();
    }

    public int getAlignment() {
        return alignment;
    }

    //将栈空间上的数据加载到寄存器中,load指令使用的地址值可能是全局标识符还有局部数据的地址，而全局单值标识符的地址直接用标签表示，但是如果是数组的话需要用gep指令表示
    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block,MachineInstruction preInstruction) {
        MachineInstruction load=null;
        //value表示要取数据的地址
        Value value=getOperand(0);
        //获取将要加载的数据要存放的寄存器类型
        int registerType=Tool.getRegisterType(type);
        //最终存储值的寄存器
        VirtualRegister store=new VirtualRegister(function.getVirRegister(),registerType,this);
        //将存放结果的寄存器当作当前寄存器的值，因为后续可能还会有指令来使用此虚拟寄存器存放的值
        setVirtualRegister(store);
        //value如果不是全局标识符那么一定会是gep指令，因为value代表一个地址，load要从value地址指向的空间取数据
        if(value instanceof GlobalVariable globalVariable){
            //获取全局标识符的标签
            Label label=Tool.getGlobalVLabel(globalVariable);
            //存放标签的地址的寄存器
            VirtualRegister storeAddress;
            if(globalVariable.getVirtualRegister()==null){
                storeAddress=new VirtualRegister(function.getVirRegister(),0,null);
                //获取标签地址，存在寄存器storeAddress
                MachineInstruction getLabelAddress=new MachineInstruction(block,null,AsmOpcode.la,storeAddress,label);
                globalVariable.setVirtualRegister(storeAddress);
                //从storeAddress地址偏移为0的地方中获取值存储到store中
                load=new MachineInstruction(block,null,registerType==0?AsmOpcode.lw:AsmOpcode.flw,store,new VirtualRegister(function.getVirRegister(),0,storeAddress,0,value));
                //更新指令流的关系
                Tool.updateInstructionRel(block,preInstruction,getLabelAddress,load);
            }
            else{
                storeAddress=new VirtualRegister(function.getVirRegister(),0,globalVariable.getVirtualRegister(),0,null);
                load=new MachineInstruction(block,null,registerType==0?AsmOpcode.lw:AsmOpcode.flw,new VirtualRegister(function.getVirRegister(),0,storeAddress,0,value));
                if(preInstruction==null){
                    block.setFirstInstruction(load);
                }
                else
                    preInstruction.setNextInstruction(load);
            }
        }
        else{
            //gep指令一定会在load指令之前被分析，因此直接获取它的虚拟寄存器即可
            VirtualRegister virtualRegister=value.getVirtualRegister();
            //创建加载指令，从virtualRegister存的地址偏移量为0的位置取出数据存放到store当中
            load=new MachineInstruction(block,null,registerType==0?AsmOpcode.lw:AsmOpcode.flw,store,new VirtualRegister(function.getVirRegister(),0,virtualRegister,0,value));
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
        Value address=getOperand(0);
        return "%"+getName()+" = load "+getType().printInform()+", "+address.getType().printInform()+" %"+address.getName();
    }
}
