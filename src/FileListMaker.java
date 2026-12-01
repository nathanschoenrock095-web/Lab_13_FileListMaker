import java.util.ArrayList;
import java.util.Scanner;
import java.io.IOException;
import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public class FileListMaker {

    private static final Scanner in = new Scanner(System.in);
    private static final ArrayList<String> list = new ArrayList<>();

    // Tracks whether the list has unsaved changes
    private static boolean needsToBeSaved = false;

    // Tracks the filename of the current list
    private static String currentFileName = null;

    // Directory where list files are stored
    private static final Path DIRECTORY =
            Paths.get(System.getProperty("user.dir"), "src");

    public static void main(String[] args) {

        boolean done = false;
        String choice;

        do {
            viewList();
            displayMenu();

            choice = SafeInput.getRegExString(in,
                            "Enter your menu choice",
                            "[AaDdIiMmOoSsCcVvQq]")
                    .toUpperCase(Locale.ROOT);

            try {
                switch (choice) {
                    case "A":
                        addItem();
                        break;

                    case "D":
                        deleteItem();
                        break;

                    case "I":
                        insertItem();
                        break;

                    case "M":
                        moveItem();
                        break;

                    case "O":
                        openFile();
                        break;

                    case "S":
                        saveFile();
                        break;

                    case "C":
                        clearList();
                        break;

                    case "V":
                        viewList();
                        break;

                    case "Q":
                        done = quitProgram();
                        break;
                }

            } catch (FileNotFoundException e) {
                System.out.println("File not found: "
                        + e.getMessage());

            } catch (IOException e) {
                System.out.println("File error: "
                        + e.getMessage());
            }

        } while (!done);

        System.out.println("Thank you for using FileListMaker!");
    }

    // Displays the menu options
    private static void displayMenu() {

        System.out.println("\n===== MENU =====");
        System.out.println("A - Add an item");
        System.out.println("D - Delete an item");
        System.out.println("I - Insert an item");
        System.out.println("M - Move an item");
        System.out.println("O - Open a list file");
        System.out.println("S - Save the current list");
        System.out.println("C - Clear the list");
        System.out.println("V - View the list");
        System.out.println("Q - Quit");
    }

    // Displays the current list and its saved status
    private static void viewList() {

        System.out.println("\n===== CURRENT LIST =====");

        if (currentFileName == null) {
            System.out.println("File: Untitled");
        } else {
            System.out.println("File: " + currentFileName);
        }

        if (needsToBeSaved) {
            System.out.println("Status: Unsaved Changes");
        } else {
            System.out.println("Status: No Unsaved Changes");
        }

        if (list.isEmpty()) {
            System.out.println("The list is empty.");
        } else {
            for (int i = 0; i < list.size(); i++) {
                System.out.println((i + 1) + ". " + list.get(i));
            }
        }
    }

    // Adds an item to the end of the list
    private static void addItem() {

        String item = SafeInput.getNonZeroLenString(in,
                "Enter the item to add");

        list.add(item);
        needsToBeSaved = true;

        System.out.println("Item added successfully.");
    }

    // Deletes an item from the list
    private static void deleteItem() {

        if (list.isEmpty()) {
            System.out.println("The list is empty.");
            return;
        }

        viewList();

        int position = SafeInput.getRangedInt(in,
                "Enter the item number to delete",
                1, list.size());

        String removedItem = list.remove(position - 1);

        needsToBeSaved = true;

        System.out.println("Deleted: " + removedItem);
    }

    // Inserts an item at a specified location
    private static void insertItem() {

        viewList();

        int position = SafeInput.getRangedInt(in,
                "Enter the position to insert",
                1, list.size() + 1);

        String item = SafeInput.getNonZeroLenString(in,
                "Enter the item to insert");

        list.add(position - 1, item);

        needsToBeSaved = true;

        System.out.println("Item inserted successfully.");
    }

    // Moves an existing item to a different location
    private static void moveItem() {

        if (list.size() < 2) {
            System.out.println(
                    "At least two items are required to move.");
            return;
        }

        viewList();

        int oldPosition = SafeInput.getRangedInt(in,
                "Enter the item number to move",
                1, list.size());

        int newPosition = SafeInput.getRangedInt(in,
                "Enter the new position",
                1, list.size());

        if (oldPosition == newPosition) {
            System.out.println("The item is already there.");
            return;
        }

        String item = list.remove(oldPosition - 1);

        list.add(newPosition - 1, item);

        needsToBeSaved = true;

        System.out.println("Moved " + item
                + " to position " + newPosition);
    }

    // Removes every item from the current list
    private static void clearList() {

        if (list.isEmpty()) {
            System.out.println("The list is already empty.");
            return;
        }

        boolean confirm = SafeInput.getYNConfirm(in,
                "Are you sure you want to clear the list");

        if (confirm) {
            list.clear();
            needsToBeSaved = true;

            System.out.println("List cleared successfully.");
        }
    }

    // Prompts for a valid text filename
    private static String getFileName() {

        String fileName = SafeInput.getRegExString(in,
                "Enter the file name",
                "[A-Za-z0-9_-]+(\\.[Tt][Xx][Tt])?");

        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            fileName += ".txt";
        }

        return fileName;
    }

    // Opens a list from disk
    private static void openFile() throws IOException {

        // Protect the current list before replacing it
        if (!checkUnsavedChanges()) {
            System.out.println("Open operation cancelled.");
            return;
        }

        String fileName = getFileName();

        Path filePath = DIRECTORY.resolve(fileName);

        if (Files.notExists(filePath)) {
            throw new FileNotFoundException(fileName);
        }

        // Read into a temporary list first.
        // If reading fails, the current list is preserved.
        ArrayList<String> loadedList =
                new ArrayList<>(Files.readAllLines(filePath));

        list.clear();
        list.addAll(loadedList);

        currentFileName = fileName;
        needsToBeSaved = false;

        System.out.println("File loaded successfully: "
                + currentFileName);

        System.out.println("Items loaded: " + list.size());
    }

    // Saves the current list to disk
    private static boolean saveFile() throws IOException {

        String fileName = currentFileName;

        // New lists require a filename
        if (fileName == null) {
            fileName = getFileName();

            Path newPath = DIRECTORY.resolve(fileName);

            // Prevent accidental overwriting of another file
            if (Files.exists(newPath)) {
                boolean overwrite = SafeInput.getYNConfirm(in,
                        "File already exists. Overwrite it");

                if (!overwrite) {
                    System.out.println("Save cancelled.");
                    return false;
                }
            }
        }

        Path filePath = DIRECTORY.resolve(fileName);

        // Write the list to a temporary file first
        Path tempFile = Files.createTempFile(
                DIRECTORY, "list-", ".tmp");

        try {
            Files.write(tempFile, list);

            // Replace the destination with the completed file
            try {
                Files.move(tempFile, filePath,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            } catch (java.nio.file.AtomicMoveNotSupportedException e) {

                Files.move(tempFile, filePath,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

        } finally {
            Files.deleteIfExists(tempFile);
        }

        // Only mark the list as saved after a successful write
        currentFileName = fileName;
        needsToBeSaved = false;

        System.out.println("File saved successfully: "
                + currentFileName);

        System.out.println("Items saved: " + list.size());

        return true;
    }

    // Checks for unsaved changes before opening or quitting
    private static boolean checkUnsavedChanges()
            throws IOException {

        if (!needsToBeSaved) {
            return true;
        }

        System.out.println("\nWARNING: You have unsaved changes!");

        boolean save = SafeInput.getYNConfirm(in,
                "Would you like to save your list");

        if (save) {
            return saveFile();
        }

        // Allow the user to cancel instead of losing changes
        return SafeInput.getYNConfirm(in,
                "Discard unsaved changes");
    }

    // Confirms quitting and protects unsaved data
    private static boolean quitProgram() throws IOException {

        boolean quit = SafeInput.getYNConfirm(in,
                "Are you sure you want to quit");

        if (!quit) {
            return false;
        }

        if (!checkUnsavedChanges()) {
            System.out.println("Quit cancelled.");
            return false;
        }

        return true;
    }
}

