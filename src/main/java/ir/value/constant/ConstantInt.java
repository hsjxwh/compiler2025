package ir.value.constant;

import ir.type.LLVMType;
import ir.identity.ValueType;

//具体的数值类不依赖其他值，因此操作数列表长度为0
public final class ConstantInt extends Constant{
    //具体数值
    private final int value;
    private ConstantInt(LLVMType type, int value) {
        super(type, ValueType.ConstantIntVal, 0);
        this.value = value;
    }

    public static ConstantInt get(LLVMType type,int value) {
        int bit=type.getBitNum();
        if(bit==1)
            return new ConstantInt(type,0x01&value);
        else if(bit==8)
            return new ConstantInt(type,0xFF&value);
        else
            return new ConstantInt(type,value);
    }

    public static ConstantInt getFalse(LLVMType type){
        if(type.getBitNum()!=1)
            throw new IllegalArgumentException("布尔类型需要i1");
        return new ConstantInt(type,0);
    }

    public static ConstantInt getTrue(LLVMType type){
        if(type.getBitNum()!=1)
            throw new IllegalArgumentException("布尔类型需要i1");
        return new ConstantInt(type,1);
    }

    @Override
    public int getDataSize() {
        return 4;
    }

    public int getValue() {
        return value;
    }

    @Override
    public String printInform() {
        return String.valueOf(value);
    }
}
