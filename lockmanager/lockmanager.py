# Copyright (c) 2020 Clemens Lutz, German Research Center for Artificial Intelligence
# Author: Clemens Lutz <clemens.lutz@dfki.de>
#
# All rights reserved.
#
# Redistribution and use in source and binary forms, with or without
# modification, are permitted provided that the following conditions are met:
#     * Redistributions of source code must retain the above copyright
#       notice, this list of conditions and the following disclaimer.
#     * Redistributions in binary form must reproduce the above copyright
#       notice, this list of conditions and the following disclaimer in the
#       documentation and/or other materials provided with the distribution.
#     * Neither the name of the <organization> nor the
#       names of its contributors may be used to endorse or promote products
#       derived from this software without specific prior written permission.
#
# THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
# ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
# WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
# DISCLAIMED. IN NO EVENT SHALL <COPYRIGHT HOLDER> BE LIABLE FOR ANY
# DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
# (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
# LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
# ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
# (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
# SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

import gettext

from IPython.display import display_html

_ = gettext.gettext


def restartkernel():
    display_html("<script>Jupyter.notebook.kernel.restart()</script>", raw=True)


class Datenbank:
    shared_locks = dict()
    exclusive_locks = dict()

    def read(self, transaktion, objekt):
        status = False
        if (
            objekt in self.shared_locks
            and transaktion in self.shared_locks[objekt]
            or objekt in self.exclusive_locks
            and self.exclusive_locks[objekt] == transaktion
        ):
            # print(_(f"Erfolg: Transaktion {transaktion} hat Object {objekt} gelesen!"))
            print(f"Success: Transaction {transaktion} has read object {objekt}!")
            status = True
        else:
            # print(_(
            #     f"Fehler: Transaktion {transaktion} besitzt keine Sperre auf Objekt"
            #     f" {objekt}!"
            # ))
            print(
                f"Error: Transaction {transaktion} does not have a lock on object {objekt}!"
            )
            status = False

        return status

    def write(self, transaktion, objekt):
        status = False
        if (
            objekt in self.exclusive_locks
            and self.exclusive_locks[objekt] == transaktion
        ):
            # print(_(f"Erfolg: Transaktion {transaktion} hat Objekt {objekt} beschrieben!"))
            print(f"Success: Transaction {transaktion} has written object {objekt}!")
            status = True
        else:
            # print(_(
            #     f"Fehler: Transaktion {transaktion} besitzt keine Schreib-Sperre auf"
            #     f" Objekt {objekt}!"
            # ))
            print(
                f"Error: Transaction {transaktion} does not have a write lock on object {objekt}!"
            )
            status = False

        return status

    def sl(self, transaktion, objekt):
        status = False
        if objekt in self.exclusive_locks:
            status = False
        elif objekt in self.shared_locks:
            self.shared_locks[objekt].add(transaktion)
            status = True
        else:
            self.shared_locks[objekt] = set([transaktion])
            status = True

        if status:
            # print(_(
            #     f"Erfolg: Transaktion {transaktion} hat Objekt {objekt} shared"
            #     " gesperrt!"
            # ))
            print(
                f"Success: Transaction {transaktion} has shared lock on object {objekt}!"
            )
        else:
            # print(_(
            #     f"Fehler: Transaktion {transaktion} konnte Objekt {objekt} nicht shared"
            #     " sperren!"
            # ))
            print(
                f"Error: Transaction {transaktion} could not acquire shared lock on object {objekt}!"
            )

        return status

    def xl(self, transaktion, objekt):
        status = False
        if objekt in self.exclusive_locks:
            status = False
        elif objekt in self.shared_locks:
            status = False
        else:
            self.exclusive_locks[objekt] = transaktion
            status = True

        if status:
            # print(_(
            #     f"Erfolg: Transaktion {transaktion} hat Objekt {objekt} exclusive"
            #     " gesperrt!"
            # ))
            print(
                f"Success: Transaction {transaktion} has exclusive lock on object {objekt}!"
            )
        else:
            # print(_(
            #     f"Fehler: Transaktion {transaktion} konnte Objekt {objekt} nicht"
            #     " exclusive sperren!"
            # ))
            print(
                f"Error: Transaction {transaktion} could not acquire exclusive lock on object {objekt}!"
            )

        return status

    def ul(self, transaktion, objekt):
        status = False
        # success = f"Erfolg: Transaktion {transaktion} hat Objekt {objekt} entsperrt!"
        success = f"Success: Transaction {transaktion} has unlocked object {objekt}!"
        # failure = f"Fehler: Objekt {objekt} war nicht gesperrt!"
        failure = f"Error: Object {objekt} was not locked!"

        try:
            if objekt in self.exclusive_locks:
                if self.exclusive_locks[objekt] != transaktion:
                    raise KeyError
                else:
                    del self.exclusive_locks[objekt]
                    print(success)
                    status = True
            elif objekt in self.shared_locks:
                if (
                    transaktion in self.shared_locks[objekt]
                    and len(self.shared_locks[objekt]) == 1
                ):
                    del self.shared_locks[objekt]
                else:
                    self.shared_locks[objekt].remove(transaktion)

                print(success)
                status = True
            else:
                print(failure)
                status = False
        except KeyError:
            # print(_(
            #     f"Fehler: Transaktion {transaktion} besitzt keine Sperre auf Objekt"
            #     f" {objekt}!"
            # ))
            print(
                f"Error: Transaction {transaktion} does not have a lock on object {objekt}!"
            )
            status = False

        return status

    def __init__(self):
        return

    def __del__(self):
        if len(self.shared_locks) != 0 or len(self.exclusive_locks) != 0:
            # print(_("Fehler: Nicht alle Sperren wurden freigegeben!"))
            print("Error: Not all locks have been released!")
        else:
            # print(_("Erfolg: Alle Sperren wurden freigegeben!"))
            print("Success: All locks have been released!")
        return
