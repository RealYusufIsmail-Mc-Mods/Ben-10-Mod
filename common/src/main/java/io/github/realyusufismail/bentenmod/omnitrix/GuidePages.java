/*
 * Copyright 2026 Yusuf Ismail
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.realyusufismail.bentenmod.omnitrix;

import com.google.common.collect.Lists;

import java.util.List;

/**
 * Runs a Field Guide chapter over as many pages as its wrapped lines need. Only the client can wrap
 * them; this half is apart from the screen so that a GameTest can ask it.
 */
public final class GuidePages {
    /** How many lines fit between a page's title and its buttons. */
    public static final int LINES = 12;

    private GuidePages() {}

    public static <T> List<List<T>> split(List<T> lines) {
        return Lists.partition(lines, LINES);
    }
}
