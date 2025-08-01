package ir.value.instruction.store;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.type.ArrayType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.Instruction;
import ir.value.instruction.UnaryInstruction;
//分配内存
public class AllocaInst extends UnaryInstruction {
    //地址空间
    private int addressSpace=0;
    //分配内容空间指向的元素类型
    private final LLVMType allocatedType;
    //对齐方式
    private final int alignment;
    //type代表要分配的内存的类型
    public AllocaInst(LLVMType type, String name, Instruction insertBefore) {
        super(type.getLlvmContext().getPointerType(type),getArraySizeIfArray(type), Opcode.Alloca,name,insertBefore);
        this.alignment=type.getAlignment();
        this.allocatedType=type;
        if(type.isVoid())
            throw new IllegalArgumentException("不能位空类型分配内存");
    }

    public AllocaInst(LLVMType type, String name, BasicBlock insertAtEnd) {
        super(type.getLlvmContext().getPointerType(type),getArraySizeIfArray(type),Opcode.Alloca,name,insertAtEnd);
        this.alignment=type.getAlignment();
        this.allocatedType=type;
        if(type.isVoid())
            throw new IllegalArgumentException("不能位空类型分配内存");
    }

    //获取数组的族元素个数，如果不是数组返回null
    public static Value getArraySizeIfArray(LLVMType type) {
        if(type instanceof ArrayType arrayType){
            return type.getLlvmContext().getConstInt(32,arrayType.getElementNums());
        }
        else
            return null;
    }

    public int getAddressSpace() {
        return addressSpace;
    }

    public void setAddressSpace(int addressSpace) {
        this.addressSpace = addressSpace;
    }

    public LLVMType getAllocatedType() {
        return allocatedType;
    }

    public int getAlignment() {
        return alignment;
    }

    //alloc在当前编译器中只会出现在局部数据的定义中,栈空间分配都采用的是整数
    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block,MachineInstruction preInstruction) {
        //获取需要分配内存空间的数组类型
        ArrayType arrayType=(ArrayType) allocatedType;
        //获取数组所需要的空间大小，单位是字节
        int size=arrayType.getSmallestElementSize()*arrayType.getSmallestElementType().getAlignment();
        //分配栈空间，address应当指向分配给数组的栈空间的首地址,因为元素类型都是4字节的，因此一定会对齐
        //因为都是在函数的入口快分配局部数组，因此可以叠加计算偏移
        VirtualRegister address=new VirtualRegister(function.getVirRegister(),0,AsmGenerate.pool.get(Register.fp),-size-function.allocSize,this);
        address.isAllocAddress=true;
        address.needAdjustAddress=true;
        address.allocSize=-size;
        //将虚拟寄存器当作当前value的虚拟寄存器
        setVirtualRegister(address);
        AsmGenerate.ssaMap.put(this,address);
        function.allocSize+=size;
        return null;
    }

    @Override
    public int getDataSize() {
        return ((ArrayType)allocatedType).getDataSize();
    }

    @Override
    public String printInform() {
        return "%"+getName()+" = alloca "+getAllocatedType().printInform();
    }
}
