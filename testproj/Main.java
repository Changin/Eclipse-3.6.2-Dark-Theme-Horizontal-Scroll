package com.example.demo;

import java.util.ArrayList;
import java.util.List;

/**
 * Sample class used to preview the Eclip Dark theme:
 * keywords, strings, numbers, comments and Javadoc.
 */
public class Main {

    // a field and a constant
    private static final int MAX_ITEMS = 42;
    private String name = "eclip-dark";

    public static void main(String[] args) {
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < MAX_ITEMS; i++) {
            items.add("item-" + i);
        }
        System.out.println("Loaded " + items.size() + " items");
    }

    /** Returns a greeting for the given person. */
    public String greet(String person) {
        if (person == null || person.isEmpty()) {
            return "Hello, world!";
        }
        return "Hello, " + person + '!';
    }
}
