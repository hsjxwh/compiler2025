package test;
import java.io.IOException;
import java.lang.Float;
import java.util.Locale;
import java.util.Scanner;

public class TestLexer {
    public static void main(String []args) throws IOException {
        String hexStr = "0x1.fffffep127";
        Scanner scanner = new Scanner(hexStr).useLocale(Locale.US);
        float value = scanner.nextFloat();
        scanner.close();

        System.out.println("Parsed value: " + value);
        System.out.println("Float.MAX_VALUE: " + Float.MAX_VALUE);
    }
}
