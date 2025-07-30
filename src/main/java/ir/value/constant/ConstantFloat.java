package ir.value.constant;

import ir.identity.ValueType;
import ir.type.LLVMType;

//具体的数值类不依赖其他值，因此操作数列表长度为0
public final class ConstantFloat extends Constant {
    private final float value;
    private ConstantFloat(LLVMType type, float value) {
        super(type, ValueType.ConstantFPVal,0);
        this.value = value;
    }

    public static ConstantFloat get(LLVMType type, float value) {
        return new ConstantFloat(type, value);
    }

    public float getValue() {
        return value;
    }

    @Override
    public int getDataSize() {
        return 4;
    }

    @Override
    public String printInform() {
        return String.valueOf(value);
    }
}
