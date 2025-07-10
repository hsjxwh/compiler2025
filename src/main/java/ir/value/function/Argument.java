package ir.value.function;

import ir.identity.ValueType;
import ir.type.LLVMType;
import ir.value.Value;

//是基础类型就直接存类型，但是是数组的话，传进来的是降维了的指针
public final class Argument extends Value {
    Function parent;
    //在函数参数列表的位置
    int index;
    public Argument(LLVMType type, String name, Function function,int index) {
        super(type, ValueType.ArgumentVal);
        parent = function;
        this.index=index;
        setName(name);
    }

    @Override
    public String printInform() {
        return name;
    }
}
