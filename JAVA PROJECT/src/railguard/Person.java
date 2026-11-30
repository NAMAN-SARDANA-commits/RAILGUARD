package railguard;

/**
 * Abstract class representing a human individual.
 * Demonstrates Core Java OOP concepts:
 * - Abstraction (cannot be instantiated directly)
 * - Encapsulation (private fields with public getters/setters)
 * - Base class for Inheritance hierarchy
 */
public abstract class Person {
    // Encapsulated private attributes
    private String name;
    private int age;

    /**
     * Parameterized Constructor
     * @param name Full name of the person
     * @param age Age in years
     */
    public Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    // Default Constructor
    public Person() {
        this.name = "Unknown";
        this.age = 0;
    }

    // Getter and Setter for Name (Encapsulation)
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Getter and Setter for Age (Encapsulation)
    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    /**
     * Abstract method representing the role of this person.
     * Demonstrates Polymorphism through subclass implementation.
     */
    public abstract String getRole();

    /**
     * Abstract method to print person details to console.
     */
    public abstract void displayDetails();
}
