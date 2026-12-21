import SwiftUI

/**
 * The whole app is a column of trees. Each tracker is its rings and its number; tap one for its
 * name and what you can do with it. The only other thing on screen is a plus.
 */
struct ContentView: View {
    @EnvironmentObject private var trackers: Trackers
    @Environment(\.scenePhase) private var phase

    @State private var open: Tracker?
    @State private var adding = false
    @State private var editing: Tracker?
    @State private var resetting: Tracker?
    @State private var deleting: Tracker?
    /** What to do once the tracker sheet has gone, so one sheet never covers another. */
    @State private var after: (() -> Void)?

    var body: some View {
        ZStack(alignment: .bottom) {
            Sol.ground.ignoresSafeArea()

            // Rings grow through the day, so a look every half minute is plenty.
            // UI tests draw once, so the screen stays still while a tap is landing.
            if Testing.on {
                trees(now: Date())
            } else {
                TimelineView(.periodic(from: .now, by: 30)) { tl in
                    trees(now: tl.date)
                }
            }

            Button { adding = true } label: {
                Image(systemName: "plus")
                    .font(.system(size: 22, weight: .light))
                    .foregroundStyle(Sol.number)
                    .frame(width: 56, height: 56)
                    .background(Circle().fill(Sol.ground))
                    .overlay(Circle().stroke(Sol.line, lineWidth: 1))
            }
            .accessibilityLabel("Add a tracker")
            .accessibilityIdentifier("add-tracker-plus")
            .padding(.bottom, 24)
        }
        .sheet(item: $open, onDismiss: { after?(); after = nil }) { t in
            TrackerSheet(
                tracker: trackers.list.first { $0.id == t.id } ?? t,
                onCheckIn: { trackers.toggleToday(t.id); open = nil },
                onReset: { after = { resetting = t }; open = nil },
                onEdit: { after = { editing = t }; open = nil },
                onDelete: { after = { deleting = t }; open = nil }
            )
            .presentationDetents([.height(250)])
            .presentationBackground(Sol.surface)
        }
        .sheet(isPresented: $adding) {
            TrackerEditor(existing: nil) { trackers.upsert($0) }
        }
        .sheet(item: $editing) { t in
            TrackerEditor(existing: t) { trackers.upsert($0) }
        }
        .alert("Start again?", isPresented: shown($resetting), presenting: resetting) { t in
            Button("Start again", role: .destructive) { trackers.slip(t.id) }
            Button("Cancel", role: .cancel) {}
        } message: { t in
            Text("\(t.name) goes back to zero and grows again from now. Your longest run and total days are kept.")
        }
        .alert("Delete \(deleting?.name ?? "")?", isPresented: shown($deleting), presenting: deleting) { t in
            Button("Delete", role: .destructive) { trackers.delete(t.id) }
            Button("Cancel", role: .cancel) {}
        } message: { _ in
            Text("Its history goes with it. A widget showing it falls back to your first tracker.")
        }
        .onChange(of: phase) { _, now in
            if now == .active { trackers.reload() }
        }
        .onOpenURL { url in
            // sol1://open?id=… from a widget opens that tracker's sheet
            let id = URLComponents(url: url, resolvingAgainstBaseURL: false)?
                .queryItems?.first { $0.name == "id" }?.value
            trackers.reload()
            open = trackers.list.first { $0.id == id }
        }
    }

    /** The column of trees, drawn for one moment. */
    private func trees(now: Date) -> some View {
        ScrollView {
            LazyVStack(spacing: 28) {
                if trackers.list.isEmpty {
                    // A bare seed, waiting. Tapping it plants the first tracker.
                    TreeButton(tracker: nil, now: now, label: "Add a tracker", identifier: "add-tracker") {
                        adding = true
                    }
                }
                ForEach(trackers.list) { t in
                    TreeButton(tracker: t, now: now, label: describe(t, t.stats(now))) { open = t }
                }
            }
            .padding(.horizontal, 28)
            .padding(.top, 24)
            .padding(.bottom, 112)
        }
    }

    private func shown(_ item: Binding<Tracker?>) -> Binding<Bool> {
        Binding(get: { item.wrappedValue != nil }, set: { if !$0 { item.wrappedValue = nil } })
    }
}

/** One tree, tappable without any highlight so the screen stays still. It breathes, slowly. */
private struct TreeButton: View {
    let tracker: Tracker?
    let now: Date
    let label: String
    var identifier: String?
    let action: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var breathe = false

    /** No breathing under Reduce Motion, or in UI tests, which wait for the app to go idle. */
    private var still: Bool { reduceMotion || Testing.on }

    var body: some View {
        let tree = Button(action: action) {
            Image(uiImage: Art.tree(tracker, now: now, side: 340))
                .resizable()
                .scaledToFit()
                .frame(maxWidth: 340)
                .scaleEffect(breathe ? 1.01 : 0.99)
                .animation(still ? nil : .easeInOut(duration: 3).repeatForever(autoreverses: true), value: breathe)
                .onAppear { if !still { breathe = true } }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)

        if let identifier {
            tree.accessibilityIdentifier(identifier)
        } else {
            tree
        }
    }
}

/** The words for one tracker: its name, where it stands, and what you can do. */
private struct TrackerSheet: View {
    let tracker: Tracker
    let onCheckIn: () -> Void
    let onReset: () -> Void
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        let s = tracker.stats()
        let habit = tracker.type == .HABIT
        VStack(alignment: .leading, spacing: 0) {
            Text(tracker.name).font(.title2)
            Group {
                if habit {
                    Text(plural(s.days, "day") + " in a row" + (s.doneToday ? " · checked in today" : ""))
                } else {
                    Text(plural(s.days, "day") + " · since " + date(millis: tracker.start).formatted(date: .abbreviated, time: .omitted))
                }
            }
            .font(.subheadline).foregroundStyle(Sol.quiet).padding(.top, 4)
            Text("Next \(s.milestone.next) · longest \(s.longest) · total \(s.total)" + (habit ? "" : " · restarts \(s.resets)"))
                .font(.footnote).foregroundStyle(Sol.quiet).padding(.top, 2)

            Group {
                if habit && !s.doneToday {
                    Button(action: onCheckIn) { Text("Check in").frame(maxWidth: .infinity) }
                        .buttonStyle(.borderedProminent)
                        .foregroundStyle(Sol.ground)
                } else {
                    Button(action: habit ? onCheckIn : onReset) {
                        Text(habit ? "Undo today" : "Start again").frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                }
            }
            .controlSize(.large)
            .padding(.top, 20)

            HStack {
                Button("Edit", action: onEdit)
                Spacer()
                Button("Delete", action: onDelete).foregroundStyle(Sol.quiet)
            }
            .padding(.top, 12)
        }
        .padding(.horizontal, 24)
        .padding(.top, 24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }
}

private struct TrackerEditor: View {
    let existing: Tracker?
    let onSave: (Tracker) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var name: String
    @State private var type: TrackerType
    @State private var start: Date

    init(existing: Tracker?, onSave: @escaping (Tracker) -> Void) {
        self.existing = existing
        self.onSave = onSave
        _name = State(initialValue: existing?.name ?? "")
        _type = State(initialValue: existing?.type ?? .COUNT)
        _start = State(initialValue: existing.map { $0.type == .COUNT ? date(millis: $0.start) : Date() } ?? Date())
    }

    var body: some View {
        NavigationStack {
            Form {
                TextField("Name", text: $name)
                    .accessibilityIdentifier("tracker-name")
                    .onChange(of: name) { _, v in if v.count > 40 { name = String(v.prefix(40)) } }
                if existing == nil {
                    Picker("Kind", selection: $type) {
                        Text("Days since").tag(TrackerType.COUNT)
                        Text("Daily habit").tag(TrackerType.HABIT)
                    }
                    .pickerStyle(.segmented)
                }
                if type == .COUNT {
                    Section("Counting from") {
                        DatePicker("Start", selection: $start, displayedComponents: [.date, .hourAndMinute])
                        Button("Now") { start = Date() }
                        Button("Midnight that day") { start = Calendar.current.startOfDay(for: start) }
                    }
                } else {
                    Section {
                        Text("Check in each day you do it. Miss a day and the count starts again.")
                            .font(.footnote).foregroundStyle(Sol.quiet)
                    }
                }
            }
            .scrollContentBackground(.hidden)
            .background(Sol.surface)
            .navigationTitle(existing == nil ? "New tracker" : "Edit tracker")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { save() }
                        .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }

    private func save() {
        let clean = name.trimmingCharacters(in: .whitespaces)
        let t: Tracker
        if var e = existing {
            e.name = clean
            if e.type == .COUNT { e.start = millis(start) }
            t = e
        } else {
            t = Tracker(id: Store.newId(), name: clean, type: type, start: type == .COUNT ? millis(start) : 0)
        }
        onSave(t)
        dismiss()
    }
}
