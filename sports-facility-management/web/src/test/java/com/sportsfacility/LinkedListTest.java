package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.sportsfacility.domain.LinkedList;

class LinkedListTest {
    @Test
    void addRemoveAndIterate() {
        LinkedList<String> list = new LinkedList<>();
        list.add("a");
        list.add("b");
        list.add("c");
        assertThat(list.remove(2)).isEqualTo("c");
        list.add("d");
        assertThat(list).containsExactly("a", "b", "d");
        assertThat(list.remove(0)).isEqualTo("a");
        list.remove(1);
        list.remove(0);
        assertThat(list.isEmpty()).isTrue();
        list.add("e");
        assertThat(list.stream().toList()).containsExactly("e");
        assertThat(list.size()).isEqualTo(1);
        assertThatThrownBy(() -> list.get(1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> list.remove(-1)).isInstanceOf(IndexOutOfBoundsException.class);
    }
}
