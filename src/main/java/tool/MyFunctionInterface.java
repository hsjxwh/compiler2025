package tool;

public class MyFunctionInterface {
    //返回值为boolean类型的双参数函数式接口
    //暂定，也许用不上int
    @FunctionalInterface
    public interface TwoProcessor<T,U> {
        boolean process(T use,U index);
    }

    @FunctionalInterface
    public interface SingleProcessor<T>{
        boolean process(T use);
    }

    public interface Processor<T>{
        boolean process(T use,int index);
    }

    public static <T> Processor<T> createProcessor(SingleProcessor<T> singleProcessor){
        return (use, index) -> singleProcessor.process(use);
    }

    public static <T> Processor<T> createProcessor(TwoProcessor<T,Integer> twoProcessor){
        return twoProcessor::process;
    }
}
