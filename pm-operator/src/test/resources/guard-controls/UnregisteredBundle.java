package guardcontrols;

import java.util.ListResourceBundle;

/** Negative control: passes an unregistered ListResourceBundle subclass to picocli. */
class UnregisteredBundle extends ListResourceBundle {

    void pass(Object command) {
        command.setResourceBundle(new UnregisteredBundle());
    }

    @Override
    protected Object[][] getContents() {
        return new Object[0][0];
    }
}
