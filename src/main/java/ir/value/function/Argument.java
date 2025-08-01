package ir.value.function;

import ir.identity.ValueType;
import ir.type.LLVMType;
import ir.value.Value;

//是基础类型就直接存类型，但是是数组的话，传进来的是降维了的指针
public final class Argument extends Value {
    Function parent;
    //在函数参数列表的位置
    int funcArgIndex;
    //如果调用者调用函数的时候将此参数放在寄存器中，那么registerId不为-1
    int registerId=-1;
    public Argument(LLVMType type, String name, Function function,int index) {
        super(type, ValueType.ArgumentVal);
        parent = function;
        this.funcArgIndex =index;
        setName(name);
    }

    public int getRegisterId() {
        return registerId;
    }

    public void setRegisterId(int registerId) {
        this.registerId = registerId;
    }

    @Override
    public String printInform() {
        return name;
    }
}
