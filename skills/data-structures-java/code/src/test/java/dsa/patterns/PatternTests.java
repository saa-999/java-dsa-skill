package dsa.patterns;

import dsa.adt.SymbolTable;
import dsa.graph.Graph;
import dsa.hash.ChainingHashMap;
import dsa.patterns.behavioral.ChainOfResponsibilityValidation;
import dsa.patterns.behavioral.CommandUndoEditor;
import dsa.patterns.behavioral.InterpreterExpression;
import dsa.patterns.behavioral.IteratorInorder;
import dsa.patterns.behavioral.MediatorChatRoom;
import dsa.patterns.behavioral.MementoTextBuffer;
import dsa.patterns.behavioral.ObserverPriceTicker;
import dsa.patterns.behavioral.StateOrderWorkflow;
import dsa.patterns.behavioral.StrategySorting;
import dsa.patterns.behavioral.TemplateMethodGraphSearch;
import dsa.patterns.behavioral.VisitorExpression;
import dsa.patterns.creational.AbstractFactoryCollections;
import dsa.patterns.creational.BuilderGraph;
import dsa.patterns.creational.FactoryMethodWordCounter;
import dsa.patterns.creational.PrototypeBoard;
import dsa.patterns.creational.SingletonIdGenerator;
import dsa.patterns.structural.AdapterQueue;
import dsa.patterns.structural.BridgePlaylist;
import dsa.patterns.structural.CompositeFileSystem;
import dsa.patterns.structural.DecoratorSymbolTable;
import dsa.patterns.structural.FacadeTextIndex;
import dsa.patterns.structural.FlyweightGlyphs;
import dsa.patterns.structural.ProxyLazyTable;
import dsa.tests.Check;
import dsa.tree.BinaryTreeTraversals.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

/** One small behavioural test per GoF pattern example. */
public final class PatternTests {

    private PatternTests() { }

    public static void run() throws Exception {
        creational();
        structural();
        behavioral();
    }

    private static void creational() {
        int fast = AbstractFactoryCollections.processJobs(new AbstractFactoryCollections.FastFamily(), "a", "b", "a");
        int pred = AbstractFactoryCollections.processJobs(new AbstractFactoryCollections.PredictableFamily(), "a", "b", "a");
        Check.assertEquals(2, fast, "Abstract Factory: fast family dedups");
        Check.assertEquals(fast, pred, "Abstract Factory: both families give the same answer");

        Graph g = BuilderGraph.vertices(3).undirected().edge(0, 1, 2.5).edge(1, 2).build();
        Check.assertEquals(2, g.edgeCount(), "Builder: edges added");
        Check.assertThrows(IndexOutOfBoundsException.class,
                () -> BuilderGraph.vertices(2).edge(0, 5).build(), "Builder: build() validates");
        Check.assertThrows(IllegalStateException.class,
                () -> BuilderGraph.vertices(2).maxEdges(1).edge(0, 1).edge(1, 0), "Builder: edge limit");

        FactoryMethodWordCounter sorted = new FactoryMethodWordCounter.Sorted();
        sorted.addText("the cat and the hat");
        Check.assertEquals(2, sorted.count("THE"), "Factory Method: counting");
        Check.assertEquals(List.of("and", "cat", "hat", "the"), sorted.words(), "Factory Method: tree gives sorted words");

        PrototypeBoard registry = new PrototypeBoard();
        PrototypeBoard.Board template = new PrototypeBoard.Board(2, 2);
        template.set(0, 0, 7);
        registry.register("start", template);
        PrototypeBoard.Board a = registry.create("start");
        a.set(0, 0, 99);
        Check.assertEquals(7, registry.create("start").get(0, 0), "Prototype: deep copy protects the template");
        template.set(0, 0, 1);
        Check.assertEquals(7, registry.create("start").get(0, 0), "Prototype: registry stored its own copy");

        long id1 = SingletonIdGenerator.INSTANCE.nextId();
        long id2 = SingletonIdGenerator.INSTANCE.nextId();
        Check.assertTrue(id2 > id1, "Singleton: ids increase");
    }

    private static void structural() throws Exception {
        AdapterQueue<String> q = AdapterQueue.overArrayDeque();
        q.enqueue("x");
        Check.assertEquals("x", q.dequeue(), "Adapter: FIFO through ArrayDeque");
        Check.assertThrows(NoSuchElementException.class, q::dequeue, "Adapter: translates null into exception");

        for (BridgePlaylist.TrackStore store : List.of(new BridgePlaylist.ArrayTrackStore(),
                new BridgePlaylist.LinkedTrackStore())) {
            BridgePlaylist.Playlist p = new BridgePlaylist.ShufflePlaylist(store, 1);
            for (int i = 0; i < 10; i++) {
                p.add("t" + i);
            }
            List<String> order = p.playOrder();
            Check.assertEquals(10, order.size(), "Bridge: shuffle keeps all tracks");
            Check.assertEquals(10, new java.util.HashSet<>(order).size(), "Bridge: shuffle is a permutation");
        }

        CompositeFileSystem.Folder root = new CompositeFileSystem.Folder("root");
        CompositeFileSystem.Folder docs = new CompositeFileSystem.Folder("docs");
        docs.add(new CompositeFileSystem.File("a.txt", 100)).add(new CompositeFileSystem.File("b.txt", 50));
        root.add(docs).add(new CompositeFileSystem.File("c.bin", 25));
        Check.assertEquals(175L, root.size(), "Composite: recursive size");
        Check.assertEquals(175L, CompositeFileSystem.totalSizeIterative(root), "Composite: iterative size");
        Check.assertThrows(IllegalArgumentException.class, () -> docs.add(root), "Composite: cycle refused");

        DecoratorSymbolTable.Counting<String, Integer> counting = new DecoratorSymbolTable.Counting<>(
                new DecoratorSymbolTable.Bounded<>(new ChainingHashMap<>(), 2));
        counting.put("a", 1);
        counting.put("b", 2);
        counting.put("a", 3);
        Check.assertThrows(IllegalStateException.class, () -> counting.put("c", 4), "Decorator: bound enforced");
        counting.get("a");
        counting.get("zzz");
        Check.assertEquals(2L, counting.lookups(), "Decorator: lookups counted");
        Check.assertEquals(1L, counting.hits(), "Decorator: hits counted");

        FacadeTextIndex index = new FacadeTextIndex();
        index.addDocument("data data data structures structures java");
        Check.assertEquals(List.of("data", "structures"), index.topWords(2), "Facade: top-k");
        Check.assertEquals(List.of("data"), index.autocomplete("da", 5), "Facade: autocomplete");

        FlyweightGlyphs fw = new FlyweightGlyphs();
        fw.type("aaaaabbbbb", "Serif", 12);
        Check.assertEquals(10, fw.documentLength(), "Flyweight: 10 characters typed");
        Check.assertEquals(2, fw.distinctGlyphObjects(), "Flyweight: only 2 glyph objects exist");
        Check.assertTrue(fw.at(0) == fw.at(4), "Flyweight: same instance shared");

        ProxyLazyTable.Lazy<String, Integer> lazy = new ProxyLazyTable.Lazy<>(ChainingHashMap::new);
        Check.assertFalse(lazy.isLoaded(), "Proxy: not loaded before use");
        lazy.put("k", 1);
        Check.assertTrue(lazy.isLoaded(), "Proxy: loaded on first use");
        SymbolTable<String, Integer> ro = new ProxyLazyTable.ReadOnly<>(lazy);
        Check.assertEquals(1, ro.get("k"), "Proxy: read-only view reads");
        Check.assertThrows(UnsupportedOperationException.class, () -> ro.put("x", 2), "Proxy: writes refused");
    }

    private static void behavioral() throws Exception {
        ChainOfResponsibilityValidation.Handler chain = ChainOfResponsibilityValidation.usernameChain();
        Check.assertEquals(Optional.empty(), chain.handle("saud_99"), "Chain: valid name accepted");
        Check.assertTrue(chain.handle("admin").isPresent(), "Chain: reserved name rejected");
        Check.assertTrue(chain.handle("ａｄｍｉｎ").isPresent(), "Chain: full-width 'admin' normalised then rejected");
        Check.assertTrue(chain.handle(null).isPresent(), "Chain: null rejected");
        Check.assertTrue(chain.handle("Bad Name!").isPresent(), "Chain: disallowed characters rejected");

        CommandUndoEditor ed = new CommandUndoEditor();
        ed.run(ed.insert(0, "hello"));
        ed.run(ed.insert(5, " world"));
        ed.run(ed.delete(0, 6));
        Check.assertEquals("world", ed.text(), "Command: executed");
        ed.undo();
        ed.undo();
        Check.assertEquals("hello", ed.text(), "Command: two undos");
        ed.redo();
        Check.assertEquals("hello world", ed.text(), "Command: redo");

        InterpreterExpression.Expr e = InterpreterExpression.parsePostfix("2 3 * x +");
        Check.assertEquals(10L, e.evaluate(Map.of("x", 4L)), "Interpreter: 2*3 + x with x=4");
        Check.assertThrows(IllegalArgumentException.class, () -> InterpreterExpression.parsePostfix("1 +"),
                "Interpreter: malformed input rejected");
        Check.assertThrows(ArithmeticException.class,
                () -> InterpreterExpression.parsePostfix("999999999999999999 999999999999999999 *").evaluate(Map.of()),
                "Interpreter: overflow detected, not wrapped");

        Check.assertEquals("((2 * 3) + x)", e.accept(new VisitorExpression.InfixPrinter()), "Visitor: printer");
        InterpreterExpression.Expr folded = e.accept(new VisitorExpression.ConstantFolder());
        Check.assertEquals("(6 + x)", folded.accept(new VisitorExpression.InfixPrinter()), "Visitor: constant folding");
        Check.assertEquals(5, e.accept(new VisitorExpression.NodeCounter()), "Visitor: node count");

        Node<Integer> tree = new Node<>(2, new Node<>(1), new Node<>(3));
        List<Integer> seen = new ArrayList<>();
        for (int v : new IteratorInorder<>(tree)) {
            seen.add(v);
        }
        Check.assertEquals(List.of(1, 2, 3), seen, "Iterator: lazy in-order");

        MediatorChatRoom.ChatRoom room = new MediatorChatRoom.ChatRoom();
        MediatorChatRoom.Participant ali = room.join("ali");
        MediatorChatRoom.Participant sara = room.join("sara");
        ali.say("hi");
        sara.whisper("ali", "hello");
        Check.assertEquals(List.of("ali: hi"), sara.inbox(), "Mediator: broadcast");
        Check.assertEquals(List.of("(private) sara: hello"), ali.inbox(), "Mediator: direct message");

        MementoTextBuffer.TextBuffer buf = new MementoTextBuffer.TextBuffer();
        MementoTextBuffer.History history = new MementoTextBuffer.History(2);
        buf.type("a");
        history.push(buf.save());
        buf.type("b");
        history.push(buf.save());
        buf.type("c");
        history.push(buf.save());
        Check.assertEquals(2, history.size(), "Memento: history bounded");
        history.pop();
        buf.restore(history.pop());
        Check.assertEquals("ab", buf.content(), "Memento: restore");
        Check.assertTrue(history.isEmpty(), "Memento: oldest snapshot was dropped");

        ObserverPriceTicker ticker = new ObserverPriceTicker();
        List<Double> chart = new ArrayList<>();
        AutoCloseable sub = ticker.subscribe(chart::add);
        ticker.subscribe(p -> {
            throw new IllegalStateException("broken listener");
        });
        ticker.publish(10.5);
        sub.close();
        ticker.publish(11.0);
        Check.assertEquals(List.of(10.5), chart, "Observer: notified once, then unsubscribed");
        Check.assertEquals(2, ticker.listenerFailures(), "Observer: failing listener isolated and counted");
        Check.assertThrows(IllegalArgumentException.class, () -> ticker.publish(Double.NaN), "Observer: NaN rejected");

        StateOrderWorkflow order = new StateOrderWorkflow();
        Check.assertThrows(IllegalStateException.class, order::ship, "State: cannot ship unpaid order");
        order.pay();
        order.ship();
        order.deliver();
        Check.assertEquals(StateOrderWorkflow.State.DELIVERED, order.state(), "State: happy path");
        Check.assertThrows(IllegalStateException.class, order::cancel, "State: cannot cancel delivered order");

        StrategySorting.Sorter sorter = new StrategySorting.Sorter();
        int[] few = {5, 3, 5, 1, 3, 3, 1, 5, 2, 4, 1, 2, 3, 4, 5, 1, 2, 3, 4, 5};
        sorter.sort(few);
        Check.assertEquals("counting", sorter.lastChoice(), "Strategy: small range picks counting sort");
        Check.assertTrue(dsa.algo.Sorts.isSorted(few), "Strategy: sorted");
        int[] wide = new java.util.Random(1).ints(1_000).toArray();
        sorter.sort(wide);
        Check.assertEquals("quick", sorter.lastChoice(), "Strategy: wide range picks quick sort");
        Check.assertTrue(dsa.algo.Sorts.isSorted(wide), "Strategy: wide sorted");

        Graph g = new Graph(5, false);
        g.addEdge(0, 1);
        g.addEdge(0, 2);
        g.addEdge(1, 3);
        g.addEdge(2, 4);
        Check.assertEquals(List.of(0, 1, 2, 3, 4), new TemplateMethodGraphSearch.BreadthFirst().search(g, 0),
                "Template Method: BFS order");
        Check.assertEquals(List.of(0, 2, 4, 1, 3), new TemplateMethodGraphSearch.DepthFirst().search(g, 0),
                "Template Method: DFS order (LIFO frontier)");
    }
}
