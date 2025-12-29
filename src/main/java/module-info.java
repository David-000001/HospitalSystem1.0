module org.example.hospitalproject {
    requires javafx.controls;
    requires javafx.fxml;


    opens org.example.hospitalproject to javafx.fxml;
    exports org.example.hospitalproject;
}