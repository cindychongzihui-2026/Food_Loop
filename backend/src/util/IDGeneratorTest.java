package util;

public class IDGeneratorTest {
   public static void main(String[] args) {

        String id1 = IDGenerator.generateId();
        String id2 = IDGenerator.generateId();
        String id3 = IDGenerator.generateId();

        System.out.println("Food ID 1: " + id1);
        System.out.println("Food ID 2: " + id2);
        System.out.println("Food ID 3: " + id3);

    } 
}
