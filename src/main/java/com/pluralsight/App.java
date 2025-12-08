package com.pluralsight;

import java.sql.*;
import java.util.Scanner;
import org.apache.commons.dbcp2.BasicDataSource;

public class App {

    static Scanner inputByUser = new Scanner(System.in);

    // static so it runs once through the entire file -- i think this may be more efficient and looks more clean
    static BasicDataSource dataSource = new BasicDataSource();

    // changed to sakila
    private static String DB_URL = "jdbc:mysql://localhost:3306/sakila";

    public static void main(String[] args) {

        if (args.length != 2) {
            System.out.println("Application needs username and password for the database to run");
            System.exit(1);
        }
        // username and password —— args[]
        String username = args[0];
        String password = args[1];

        // connection to sql - driver --> datasource
        //BasicDataSource dataSource = new BasicDataSource();

        dataSource.setUrl(DB_URL);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        try (Connection theConnection = dataSource.getConnection()) {
            System.out.println("Connected to the database\n");

            // menu loop
            menuHomeScreen(theConnection);

        } catch (SQLException e) {
            System.out.println("Problem connecting to the database: " + e.getMessage());
        }
    }

    // menu w/ my methods for ease
    private static void menuHomeScreen(Connection theConnection) {
        while (true) {
            int choice = HomeScreen();

            switch (choice) {
                case 1 -> findActorByName(theConnection);
                case 2 -> moviesForCorrespondingActor(theConnection);
                case 3 -> insertCountry(theConnection);
                case 4 -> insertCountryWithGeneratedKey(theConnection);
                case 5 -> updateCountryName(theConnection);
                case 6 -> deleteCountry(theConnection);
                case 0 -> {
                    System.out.println("See ya!!!");
                    System.exit(0);
                }
                default -> System.out.println("Can't compute option.\n");
            }
        }
    }

    private static int HomeScreen() {
        System.out.print("""
                What do you want to do?
                
                1) Find actors by last name
                2) List movies for an actor
                3) Add a country
                4) Create a new country (show a new id)
                5) Update a country name
                6) Delete a country
                OR
                0) Exit
                
                Select an option:
                """);

        while (!inputByUser.hasNextInt()) { // while no int/number input
            System.out.print("Please enter a number: ");
            inputByUser.next(); // discard invalid input

        }

        int choice = inputByUser.nextInt(); // number input
        inputByUser.nextLine(); // damage control for extra line

        System.out.println();
        return choice;
    }

    // prompt users for last name
    // list all actors with last name
    private static void findActorByName(Connection theConnection) {

        System.out.print("Enter the last name of an actor: ");
        String lastName = inputByUser.nextLine().trim();

        String query = """
                SELECT actor_id, first_name, last_name
                FROM actor
                WHERE last_name = ?
                ORDER BY first_name, last_name;
                """;

        // my prep statement, try with resources and nested try
        try (PreparedStatement statement = theConnection.prepareStatement(query)) {
            statement.setString(1, lastName);

            try (ResultSet results = statement.executeQuery()) {

                // checking if named rows exist
                if(results.next()) {
                    System.out.println("\nActors with last name '" + lastName + "': \n");
                    System.out.println("""
                             ID | Name
                            |---------|\n
                            """);

                    // do while loop to find actor while loops through rows
                    do {
                        int actorId = results.getInt("actor_id");
                        String first = results.getString("first_name");
                        String last = results.getString("last_name");

                        System.out.printf("%-4d | %s %s%n", actorId, first, last);
                    }

                    while (results.next());

                } else {
                    System.out.println("\nNo actors found with last name '" + lastName + "'.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Sorry ;-; couldn't search actors: " + e.getMessage());
        }

        System.out.println();
    }

    // prompt for users input for first and last names
    // i then need to list movies for that corresponding actor
    private static void moviesForCorrespondingActor(Connection theConnection) {

        System.out.println("Enter the first name of the actor: ");
        String firstName = inputByUser.nextLine().trim();

        System.out.println("Enter the last name of the actor: ");
        String lastName = inputByUser.nextLine().trim();

        String query = """
                SELECT f.title
                FROM actor a
                LEFT JOIN film_actor fa ON a.actor_id = fa.actor_id
                LEFT JOIN film f ON fa.film_id = f.film_id
                WHERE a.first_name = ?
                  AND a.last_name = ?
                ORDER BY f.title;
                """;

        try (PreparedStatement statement = theConnection.prepareStatement(query)) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    System.out.println("\nFilms starring " + firstName + " " + lastName + ":\n");

                    do {
                        String title = results.getString("title");
                        System.out.println("- " + title);
                    } while (results.next());

                } else {
                    System.out.println("\nNo films found for actor: " + firstName + " " + lastName);
                }
            }

        } catch (SQLException e) {
            System.out.println("Sorry ;-; couldn't load films: " + e.getMessage());
        }
    }

    // insert a new country (no need for the new id)
    private static void insertCountry(Connection theConnection) {

        System.out.print("Enter the country name to add: ");
        String countryName = inputByUser.nextLine().trim();

        // error correction note: if i don't add parenthesis, sql thinks im adding values for both columns in country table
        String sql = """ 
            INSERT INTO country (country)
            VALUES ?;
            """;

        try (PreparedStatement statement = theConnection.prepareStatement(sql)) {
            // set the parameter
            statement.setString(1, countryName);

            // run insert
            int rows = statement.executeUpdate();

            System.out.printf("Rows inserted: %d\n", rows);

        } catch (SQLException e) {
            System.out.println("Sorry, couldn't insert country: " + e.getMessage());
        }
    }

    // insert a country and show the new country_id
    private static void insertCountryWithGeneratedKey(Connection theConnection) {

        System.out.print("Enter the country name to add: ");
        String countryName = inputByUser.nextLine().trim();

        String sql = """
            INSERT INTO country (country)
            VALUES ?;
            """;

        // returning generated keys
        try (PreparedStatement statement = theConnection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, countryName);

            int rows = statement.executeUpdate();
            System.out.printf("Rows inserted: %d\n", rows);

            // get the generated country_id int value
            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    long newId = keys.getLong(1); // first column = country_id
                    System.out.printf("New country_id: %d%\n", newId);
                } else {
                    System.out.println("No key returned.\n");
                }
            }

        } catch (SQLException e) {
            System.out.println("Sorry ;-; couldn't insert country: " + e.getMessage());
        }
    }

    //
    private static int readIntFromUser() {
        while (!inputByUser.hasNextInt()) {
            System.out.print("Please enter a number: ");
            inputByUser.nextLine();

        }
        int value = inputByUser.nextInt();
        inputByUser.nextLine();
        return value;
    }

    // updating countrys name method here
    private static void updateCountryName(Connection theConnection) {

        System.out.print("Enter the country_id to update: ");
        int id = readIntFromUser();

        System.out.print("Enter the new country name: ");
        String newName = inputByUser.nextLine();

        String sql = """
            UPDATE country
            SET country = ?
            WHERE country_id = ?;
            """;

        try (PreparedStatement statement = theConnection.prepareStatement(sql)) {

            statement.setString(1, newName);
            statement.setInt(2, id);

            int rows = statement.executeUpdate();
            System.out.printf("Rows updated: %d\n", rows);

        } catch (SQLException e) {
            System.out.println("Sorry ;-; couldn't update country: " + e.getMessage());
        }
    }


    // CRUD - D
    // deleting a country - nuclear bombing a country from sql
    private static void deleteCountry(Connection theConnection) {

        System.out.print("Enter the country_id to delete: ");
        int id = readIntFromUser();

        String sql = """
            DELETE FROM country
            WHERE country_id = ?;
            """;

        try (PreparedStatement statement = theConnection.prepareStatement(sql)) {

            statement.setInt(1, id);

            int rows = statement.executeUpdate();
            System.out.printf("Rows deleted: %d\n", rows);

        } catch (SQLException e) {
            System.out.println("Sorry we couldn't delete country: " + e.getMessage());
        }
    }



}