package ir.value.constant;

import ir.Module;
import ir.type.LLVMType;

public class GlobalValue extends Constant {
    int linkage;
    LLVMType valueType;
    int addressSpace=0;
    public Module parent;

    public GlobalValue(LLVMType type, int subClass,int length,int linkage,String name) {
        super(type.getLlvmContext().getPointerType(type),subClass,length);
        setName(name);
        valueType=type;
        this.linkage = linkage;
    }


    //获取指针指向的类型
    public LLVMType getValueType() {
        return valueType;
    }
}
