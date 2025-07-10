package ir.type;

import ir.LLVMContext;
import ir.identity.LLVMTypesEN;

public class FloatType extends LLVMType{
    public FloatType(LLVMContext context){
        super(context, LLVMTypesEN.FloatType32);
        setBitNum(32);
        setAlignment(4);
    }

    @Override
    public String printInform() {
        return "float";
    }
}
