"""Two pseudo terminals joined to each other, for the tests of the serial adapter. Standard library only."""
import os
import pty
import select
import tty

first_master, first_slave = pty.openpty()
second_master, second_slave = pty.openpty()
tty.setraw(first_slave)
tty.setraw(second_slave)
print(os.ttyname(first_slave), os.ttyname(second_slave), flush=True)
other = {first_master: second_master, second_master: first_master}
while True:
    for source in select.select(list(other), [], [])[0]:
        os.write(other[source], os.read(source, 1024))
