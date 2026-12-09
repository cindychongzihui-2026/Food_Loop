
package model;

/** Represents a student account. */
public class Student extends User {

    private String matricNo;

    public Student(String userId, String name, String email,
                   String passwordHash, boolean active,
                   String matricNo) {

        super(userId, name, email, passwordHash, active);

        this.matricNo = matricNo;
    }

    public String getMatricNo() {
        return matricNo;
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }
}
