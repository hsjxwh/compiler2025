package table;


import org.bytedeco.llvm.LLVM.LLVMTypeRef;

import static org.bytedeco.llvm.global.LLVM.*;

//类型
public class Type {
    String type;
    LLVMTypeRef llvmTypeRef;

    public Type(String type) {
        this.type = type;
        switch (type){
            case "int":
                this.llvmTypeRef=LLVMInt32Type();
                break;
            case "float":
                this.llvmTypeRef=LLVMFloatType();
                break;
            case "void":
                this.llvmTypeRef=LLVMVoidType();
        }
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LLVMTypeRef getLlvmTypeRef() {
        return llvmTypeRef;
    }

    public void setLlvmTypeRef(LLVMTypeRef llvmTypeRef) {
        this.llvmTypeRef = llvmTypeRef;
    }
}
