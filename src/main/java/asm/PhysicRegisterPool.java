package asm;

import asm.identity.Register;

import java.util.HashMap;
import java.util.Map;

//物理寄存器池
public final class PhysicRegisterPool {
    private final Map<Integer,PhysicRegister> pool=new HashMap<>();
    public PhysicRegisterPool(){
        for(int i=0;i< Register.ft11;i++){
            pool.put(i,new PhysicRegister(i));
        }
    }
    public PhysicRegister get(int id){
        return pool.get(id);
    }
}
