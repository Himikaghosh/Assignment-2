import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.text.SimpleDateFormat;

class InvalidDurationException extends Exception {
    public InvalidDurationException(String message) {
        super(message);
    }
}

interface Playable {
    void playSample();
}

abstract class LibraryItem {
    private int id;
    private String title;
    private String author;
    protected boolean isAvailable;
    protected LocalDate borrowDate;

    public LibraryItem(int id, String title, String author) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isAvailable = true;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public boolean isAvailable() { return isAvailable; }

    public void borrow(int days) throws InvalidDurationException {
        if (!isAvailable) throw new IllegalStateException("Item is not available to borrow.");
        isAvailable = false;
        borrowDate = LocalDate.now();
    }

    public void returnItem(Map<Integer, Double> fines, int daysAllowed, double finePerDay) {
        if (isAvailable) throw new IllegalStateException("Item was not borrowed.");
        long borrowedDays = ChronoUnit.DAYS.between(borrowDate, LocalDate.now());
        if (borrowedDays > daysAllowed) {
            fines.put(getId(), (borrowedDays - daysAllowed) * finePerDay);
        }
        isAvailable = true;
        borrowDate = null;
    }

    @Override
    public String toString() {
        return getTitle() + " by " + getAuthor() +
               (isAvailable ? " (Available)" : " (Borrowed)");
    }
}

// Book
class Book extends LibraryItem {
    private int pageCount;
    public Book(int id, String title, String author, int pageCount) {
        super(id, title, author);
        this.pageCount = pageCount;
    }
    public int getPageCount() { return pageCount; }
}

// Audiobook
class Audiobook extends LibraryItem implements Playable {
    private double durationInHours;
    public Audiobook(int id, String title, String author, double durationInHours) {
        super(id, title, author);
        this.durationInHours = durationInHours;
    }
    public double getDurationInHours() { return durationInHours; }
    @Override
    public void playSample() {
        System.out.println("Playing sample of audiobook: " + getTitle());
    }
}

// EMagazine
class EMagazine extends LibraryItem {
    private int issueNumber;
    public EMagazine(int id, String title, String author, int issueNumber) {
        super(id, title, author);
        this.issueNumber = issueNumber;
    }
    public int getIssueNumber() { return issueNumber; }
    public void archiveIssue() {
        System.out.println("Archiving issue #" + issueNumber + " of " + getTitle());
    }
}

class LibraryItemRenderer extends DefaultListCellRenderer {
    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value,
                                                  int index, boolean isSelected, boolean cellHasFocus) {
        super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        if (value instanceof LibraryItem item) {
            // Color coding
            setForeground(item.isAvailable() ? Color.GREEN.darker() : Color.RED.darker());

            // Tooltip
            if (item instanceof Book b) setToolTipText("Pages: " + b.getPageCount());
            else if (item instanceof Audiobook a) setToolTipText("Duration: " + a.getDurationInHours() + " hrs");
            else if (item instanceof EMagazine m) setToolTipText("Issue #: " + m.getIssueNumber());
        }
        return this;
    }
}

// Main Swing application
public class LibraNetSwingSearchFilter extends JFrame implements ActionListener {
    private java.util.List<LibraryItem> items = new ArrayList<>();
    private java.util.List<LibraryItem> filteredItems = new ArrayList<>();
    private Map<Integer, Double> fines = new HashMap<>();
    private JTextArea output;
    private JList<LibraryItem> itemList;
    private JTextField searchField;
    private JComboBox<String> typeFilter;
    private JComboBox<Integer> borrowDuration;
    private JList<String> historyList;
    private DefaultListModel<String> historyModel;

    private JButton borrowBtn, returnBtn, playBtn, archiveBtn, searchBtn, resetBtn;

    public LibraNetSwingSearchFilter() {
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); }
        catch (Exception ignored) {}

        items.add(new Book(1, "Java Basics", "John Doe", 300));
        items.add(new Audiobook(2, "AI Revolution", "Jane Smith", 12.5));
        items.add(new EMagazine(3, "Tech Weekly", "Editorial", 45));
        items.add(new Book(4, "Data Structures", "Mark Allen", 500));
        items.add(new Audiobook(5, "Machine Learning Guide", "Andrew Ng", 15.0));
        items.add(new EMagazine(6, "Science Monthly", "Editorial", 120));
        filteredItems.addAll(items);

        setTitle("Himika's LibraNet Library");
        setSize(1000, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        JPanel topPanel = new JPanel(new FlowLayout());
        searchField = new JTextField(20);
        searchBtn = new JButton("Search");
        resetBtn = new JButton("Reset");
        typeFilter = new JComboBox<>(new String[]{"All", "Book", "Audiobook", "EMagazine"});
        borrowDuration = new JComboBox<>(new Integer[]{3,5,7,10,14});
        topPanel.add(new JLabel("Search:")); topPanel.add(searchField); topPanel.add(searchBtn);
        topPanel.add(resetBtn); topPanel.add(new JLabel("Type:")); topPanel.add(typeFilter);
        topPanel.add(new JLabel("Borrow Days:")); topPanel.add(borrowDuration);
        add(topPanel, BorderLayout.NORTH);

        itemList = new JList<>(filteredItems.toArray(new LibraryItem[0]));
        itemList.setCellRenderer(new LibraryItemRenderer());
        JScrollPane listScroll = new JScrollPane(itemList);
        listScroll.setPreferredSize(new Dimension(350,0));
        add(listScroll, BorderLayout.WEST);

        JPanel actionPanel = new JPanel();
        borrowBtn = new JButton("Borrow");
        returnBtn = new JButton("Return");
        playBtn = new JButton("Play Audiobook");
        archiveBtn = new JButton("Archive Magazine");
        actionPanel.add(borrowBtn); actionPanel.add(returnBtn);
        actionPanel.add(playBtn); actionPanel.add(archiveBtn);
        add(actionPanel, BorderLayout.SOUTH);

        JPanel centerPanel = new JPanel(new GridLayout(2,1));
        output = new JTextArea(); output.setEditable(false);
        output.setBorder(new TitledBorder("Action Output"));
        JScrollPane outScroll = new JScrollPane(output);
        centerPanel.add(outScroll);

        historyModel = new DefaultListModel<>();
        historyList = new JList<>(historyModel);
        historyList.setBorder(new TitledBorder("Borrow/Return History"));
        JScrollPane histScroll = new JScrollPane(historyList);
        centerPanel.add(histScroll);

        add(centerPanel, BorderLayout.CENTER);

        searchBtn.addActionListener(this); resetBtn.addActionListener(this);
        typeFilter.addActionListener(this); borrowBtn.addActionListener(this);
        returnBtn.addActionListener(this); playBtn.addActionListener(this);
        archiveBtn.addActionListener(this);

        showLibrary("Library System Initialized");
    }

    private void showLibrary(String header) {
        output.setText(header + "\n");
        for (LibraryItem item : filteredItems) output.append(item.toString()+"\n");
    }

    private void addHistory(String entry) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        historyModel.addElement(timestamp + " → " + entry);
        if(historyModel.size()>10) historyModel.remove(0); // keep last 10 actions
    }

    private void applyFilters() {
        String query = searchField.getText().toLowerCase();
        String selectedType = (String) typeFilter.getSelectedItem();
        filteredItems.clear();
        for (LibraryItem item : items) {
            boolean matchesSearch = item.getTitle().toLowerCase().contains(query)
                    || item.getAuthor().toLowerCase().contains(query);
            boolean matchesType = selectedType.equals("All")
                    || (selectedType.equals("Book") && item instanceof Book)
                    || (selectedType.equals("Audiobook") && item instanceof Audiobook)
                    || (selectedType.equals("EMagazine") && item instanceof EMagazine);
            if(matchesSearch && matchesType) filteredItems.add(item);
        }
        itemList.setListData(filteredItems.toArray(new LibraryItem[0]));
        showLibrary("Applied Filters → Search: '"+query+"', Type: "+selectedType);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        try {
            if(e.getSource()==searchBtn || e.getSource()==typeFilter) applyFilters();
            else if(e.getSource()==resetBtn) {
                searchField.setText(""); typeFilter.setSelectedIndex(0);
                filteredItems.clear(); filteredItems.addAll(items);
                itemList.setListData(filteredItems.toArray(new LibraryItem[0]));
                showLibrary("Library Reset");
            } else {
                LibraryItem selected = itemList.getSelectedValue();
                if(selected==null) { output.setText("Please select an item first."); return; }
                int days = (Integer) borrowDuration.getSelectedItem();
                output.setText(""); // clear previous
                if(e.getSource()==borrowBtn) {
                    selected.borrow(days);
                    output.append("Borrowed: "+selected.getTitle()+" for "+days+" days\n");
                    addHistory("Borrowed: "+selected.getTitle());
                } else if(e.getSource()==returnBtn) {
                    selected.returnItem(fines, days, 10.0);
                    output.append("Returned: "+selected.getTitle()+"\n");
                    if(fines.containsKey(selected.getId())) {
                        JOptionPane.showMessageDialog(this,
                                "Fine for "+selected.getTitle()+": ₹"+fines.get(selected.getId()),
                                "Fine Details", JOptionPane.INFORMATION_MESSAGE);
                    }
                    addHistory("Returned: "+selected.getTitle());
                } else if(e.getSource()==playBtn) {
                    if(selected instanceof Playable p) {
                        p.playSample(); output.append("Playing sample: "+selected.getTitle()+"\n");
                        addHistory("Played audiobook: "+selected.getTitle());
                    } else output.append("Error: Only audiobooks can be played.\n");
                } else if(e.getSource()==archiveBtn) {
                    if(selected instanceof EMagazine m) {
                        m.archiveIssue(); output.append("Archived magazine: "+selected.getTitle()+"\n");
                        addHistory("Archived magazine: "+selected.getTitle());
                    } else output.append("Error: Only magazines can be archived.\n");
                }
                itemList.setListData(filteredItems.toArray(new LibraryItem[0]));
            }
        } catch(Exception ex) {
            output.setText("Error: "+ex.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LibraNetSwingSearchFilter().setVisible(true));
    }
}
