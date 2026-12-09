package cli;

import java.util.Scanner;
import model.User;

/**
 * Shared contract for authenticated CLI modules.
 */
public interface ConsoleMenu {

    void show(Scanner scanner, User currentUser);
}
