package ir;

import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.function.Function;
import ir.value.instruction.PHINode;

import java.util.ArrayDeque;
import java.util.ArrayList;

public final class SimplifyPhi {
    //简化phinode节点
    public static void simplify(BasicBlock block) {
        ArrayDeque<PHINode> phiNodes=block.getPhiNodes();
        ArrayDeque<PHINode> stillStay=new ArrayDeque<>();
        while (!phiNodes.isEmpty()){
            PHINode phiNode=phiNodes.pop();
            Value firstV=phiNode.getOperand(1);
            for(int i=1,len=phiNode.sourceNum();i<len;i++){
                Value sourceValue=phiNode.getOperand(2*i+1);
                if(sourceValue!=firstV){
                    stillStay.push(phiNode);
                    break;
                }
                //所有值相等则替换
                if(i==len-1){
                    phiNode.replaceAllPhiUsesWith(firstV);
                    phiNode.removeInstruction();
                }
            }
        }
        while(!stillStay.isEmpty()){
            phiNodes.push(stillStay.pop());
        }
    }
    public static void simplify(Module module){
        ArrayList<Function> functions=module.getFunctionsOrder();
        for(Function function:functions){
            BasicBlock basicBlock=function.getHead();
            while(basicBlock!=null){
                simplify(basicBlock);
                basicBlock=basicBlock.nextBlock;
            }
        }
    }
}
