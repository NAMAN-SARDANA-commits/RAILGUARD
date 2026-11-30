package railguard;

/**
 * Passenger class extending Person.
 * Demonstrates Core Java OOP concepts:
 * - Inheritance (extends Person)
 * - Method Overriding (overrides displayDetails, getRole, and toString)
 * - Encapsulation (private gender attribute with getter/setter)
 * - Validation logic
 */
public class Passenger extends Person {
    private String gender; // Male, Female, Other

    /**
     * Parameterized Constructor using super keyword to invoke parent constructor.
     * @param name Full name
     * @param age Age
     * @param gender Gender
     */
    public Passenger(String name, int age, String gender) {
        super(name, age);
        this.gender = gender;
    }

    public Passenger() {
        super();
        this.gender = "Unspecified";
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    /**
     * Validates passenger details according to business rules.
     * Throws IllegalArgumentException with friendly message if invalid.
     */
    public boolean validate() {
        if (getName() == null || getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Passenger name cannot be blank.");
        }
        if (getAge() <= 0 || getAge() > 120) {
            throw new IllegalArgumentException("Passenger age must be a valid number between 1 and 120.");
        }
        if (gender == null || gender.trim().isEmpty()) {
            throw new IllegalArgumentException("Passenger gender must be specified.");
        }
        return true;
    }

    @Override
    public String getRole() {
        return "Passenger";
    }

    @Override
    public void displayDetails() {
        System.out.printf("  [Passenger] Name: %-20s | Age: %-3d | Gender: %s%n",
                getName(), getAge(), gender);
    }

    @Override
    public String toString() {
        return getName() + " (" + getAge() + ", " + gender + ")";
    }
}
