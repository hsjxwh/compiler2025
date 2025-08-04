package ir.value.function;

import ir.identity.ValueType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.Value;
import ir.value.instruction.GetElementPtrInst;

//是基础类型就直接存类型，但是是数组的话，传进来的是降维了的指针
public final class Argument extends Value {
    Function parent;
    //在函数参数列表的位置
    int funcArgIndex;
    //如果调用者调用函数的时候将此参数放在寄存器中，那么registerId不为-1
    int registerId=-1;
    //当前函数基于更新后的fp（指向存储旧fp的地址）的偏移，会是正数，因为是调用者传递过来的
    int stackOffsetOrderIndex=-1;
    int size=0;
    public Argument(LLVMType type, String name, Function function,int index) {
        super(type, ValueType.ArgumentVal);
        parent = function;
        this.funcArgIndex =index;
        setName(name);
        if(type instanceof PointerType)
            size=8;
        else
            size=4;
    }

    public int getRegisterId() {
        return registerId;
    }

    public int getStackOffsetOrderIndex() {
        return stackOffsetOrderIndex;
    }

    public void setStackOffsetOrderIndex(int stackOffsetOrderIndex) {
        this.stackOffsetOrderIndex = stackOffsetOrderIndex;
    }

    @Override
    public int getDataSize() {
        return size;
    }

    public void setRegisterId(int registerId) {
        this.registerId = registerId;
    }

    @Override
    public String printInform() {
        return name;
    }
}
