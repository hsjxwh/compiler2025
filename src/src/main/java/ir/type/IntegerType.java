package ir.type;

import ir.LLVMContext;
import ir.identity.LLVMTypesEN;

public class IntegerType extends LLVMType{
    public IntegerType(LLVMContext context, int numBits){
        super(context, LLVMTypesEN.IntegerTypeBit);
        setSubClassData(numBits);
        setBitNum(numBits);
        setAlignment(Math.max(1,numBits/8));
    }

    @Override
    public String printInform() {
        return "i"+getBitNum();
    }
}
