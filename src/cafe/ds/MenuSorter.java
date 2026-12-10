package cafe.ds;

import cafe.model.MenuItem;

import java.util.List;

// This class sorts the menu by price using bubble sort.
public class MenuSorter {
    public static void sortByPrice(List<MenuItem> menu) {
        for (int i = 0; i < menu.size() - 1; i++) {
            for (int j = 0; j < menu.size() - 1 - i; j++) {
                if (menu.get(j).getPrice() > menu.get(j + 1).getPrice()) {
                    MenuItem temp = menu.get(j);
                    menu.set(j, menu.get(j + 1));
                    menu.set(j + 1, temp);
                }
            }
        }
    }
}