package ir;

import table.SymbolTable;

public final class GlobalStore {
    public static SymbolTable symbolTable;
    public static Module module;
    public static LLVMContext globalContext;
    public GlobalStore(SymbolTable symbolTable, Module module, LLVMContext context) {
        GlobalStore.symbolTable =symbolTable;
        GlobalStore.module = module;
        GlobalStore.globalContext = context;
    }
}
