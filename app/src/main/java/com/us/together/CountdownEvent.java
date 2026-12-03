
package com.us.together;

public class CountdownEvent {

    private String id;
    private String title;
    private String date;
    private String note;
    private boolean selected;

    public CountdownEvent(
            String id,
            String title,
            String date,
            String note,
            boolean selected
    ) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.note = note;
        this.selected = selected;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDate() {
        return date;
    }

    public String getNote() {
        return note;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
