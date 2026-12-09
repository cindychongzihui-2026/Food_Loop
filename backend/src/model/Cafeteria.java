
package model;

/** Represents a cafeteria account. */
public class Cafeteria extends User {

    private String cafeteriaName;
    private String location;

    public Cafeteria(String userId, String name, String email,
                     String passwordHash, boolean active,
                     String cafeteriaName, String location) {

        super(userId, name, email, passwordHash, active);

        this.cafeteriaName = cafeteriaName;
        this.location = location;
    }

    public String getCafeteriaName() {
        return cafeteriaName;
    }

    public String getLocation() {
        return location;
    }

    @Override
    public String getRole() {
        return "CAFETERIA";
    }
}

