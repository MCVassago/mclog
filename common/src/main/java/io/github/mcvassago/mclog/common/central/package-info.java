/**
 * The client side of the central server ({@code MCEngine/server-expressjs}).
 *
 * <p>{@link io.github.mcvassago.mclog.common.central.CentralLogStore} is the
 * {@code database.type: central} log store: entries, embeddings and the vector search all live
 * under the server's {@code /api/mclog} routes, which is also the RAG data the central server's
 * own agent searches for MCAgents' {@code ask_global}.</p>
 */
package io.github.mcvassago.mclog.common.central;
