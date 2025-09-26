package com.example.hogwarts;

import com.example.hogwarts.controller.LoginController;
import com.example.hogwarts.data.DataStore;
import com.example.hogwarts.view.LoginView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;

public class HogwartsApplication extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Hogwarts Artifacts Management System");

        // Initialize login view and controller
        LoginView loginView = new LoginView();
        LoginController loginController = new LoginController(loginView);

        Scene scene = new Scene(loginView, 400, 300);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        System.out.println("Application is closing. Saving data...");
        DataStore.getInstance().saveToJson();
        System.out.println("Data save process completed on application exit.");
    }

    public static void main(String[] args) {
        launch(args);
    }
}

