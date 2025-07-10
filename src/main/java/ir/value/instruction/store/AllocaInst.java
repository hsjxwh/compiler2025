package ir.value.instruction.store;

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

    @Override
    public String printInform() {
        return "%"+getName()+" = alloca "+getAllocatedType().printInform();
    }
}
