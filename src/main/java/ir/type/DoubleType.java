package ir.type;

import ir.LLVMContext;
import ir.identity.LLVMTypesEN;

public class DoubleType extends LLVMType{
    public DoubleType(LLVMContext context) {
        super(context, LLVMTypesEN.DoubleType64);
        setBitNum(64);
        setAlignment(8);
    }
}
